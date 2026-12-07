package com.example.myapplication.core.common

import com.example.myapplication.core.network.ApiErrorParser
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface AppError {
    val message: String

    data class Validation(
        override val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap()
    ) : AppError

    data class Unauthorized(override val message: String) : AppError
    data class Forbidden(override val message: String) : AppError
    data class NotFound(override val message: String) : AppError
    data class Conflict(override val message: String) : AppError
    data class Network(override val message: String) : AppError
    data class Server(override val message: String, val code: Int) : AppError
    data class Unknown(override val message: String) : AppError
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val error: AppError) : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Error -> this
}

suspend inline fun <T> safeApiCall(crossinline block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (he: HttpException) {
        val rawBody = he.response()?.errorBody()?.string()
        ApiResult.Error(ApiErrorParser.parseHttpError(he.code(), rawBody))
    } catch (ste: SocketTimeoutException) {
        ApiResult.Error(AppError.Network("Koneksi timeout. Periksa jaringan atau alamat server."))
    } catch (uhe: UnknownHostException) {
        ApiResult.Error(AppError.Network("Server tidak dapat dijangkau. Periksa koneksi internet Anda."))
    } catch (ioe: IOException) {
        ApiResult.Error(AppError.Network("Gagal terhubung ke server: ${ioe.localizedMessage ?: "Kesalahan jaringan"}"))
    } catch (t: Throwable) {
        ApiResult.Error(AppError.Unknown(t.localizedMessage ?: "Terjadi kesalahan yang tidak terduga."))
    }
}

suspend inline fun safeApiCallUnit(crossinline block: suspend () -> Response<Unit>): ApiResult<Unit> {
    return try {
        val response = block()
        if (response.isSuccessful) {
            ApiResult.Success(Unit)
        } else {
            val rawBody = response.errorBody()?.string()
            ApiResult.Error(ApiErrorParser.parseHttpError(response.code(), rawBody))
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (ste: SocketTimeoutException) {
        ApiResult.Error(AppError.Network("Koneksi timeout. Periksa jaringan atau alamat server."))
    } catch (uhe: UnknownHostException) {
        ApiResult.Error(AppError.Network("Server tidak dapat dijangkau. Periksa koneksi internet Anda."))
    } catch (ioe: IOException) {
        ApiResult.Error(AppError.Network("Gagal terhubung ke server: ${ioe.localizedMessage ?: "Kesalahan jaringan"}"))
    } catch (t: Throwable) {
        ApiResult.Error(AppError.Unknown(t.localizedMessage ?: "Terjadi kesalahan yang tidak terduga."))
    }
}