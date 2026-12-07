package com.example.myapplication.core.network

import com.example.myapplication.core.common.AppError
import kotlinx.serialization.json.Json

object ApiErrorParser {
    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseHttpError(statusCode: Int, rawBody: String?): AppError {
        val problem = rawBody?.takeIf { it.isNotBlank() }?.let { body ->
            runCatching { lenientJson.decodeFromString<ProblemDetailsDto>(body) }.getOrNull()
        }

        val fieldErrors = problem?.errors.orEmpty()
        val flattenedFieldErrors = fieldErrors.values
            .flatten()
            .filter { it.isNotBlank() }
            .distinct()

        val resolvedMessage = when {
            flattenedFieldErrors.isNotEmpty() -> flattenedFieldErrors.joinToString("\n")
            !problem?.detail.isNullOrBlank() -> problem!!.detail!!
            !problem?.title.isNullOrBlank() && problem?.status != null -> problem!!.title!!
            else -> defaultMessageForStatus(statusCode)
        }

        return when (statusCode) {
            400 -> AppError.Validation(resolvedMessage, fieldErrors)
            401 -> AppError.Unauthorized(resolvedMessage)
            403 -> AppError.Forbidden(resolvedMessage)
            404 -> AppError.NotFound(resolvedMessage)
            409 -> AppError.Conflict(resolvedMessage)
            in 500..599 -> AppError.Server(resolvedMessage, statusCode)
            else -> AppError.Unknown(resolvedMessage)
        }
    }

    private fun defaultMessageForStatus(statusCode: Int): String = when (statusCode) {
        400 -> "Permintaan tidak valid. Periksa kembali data yang Anda isi."
        401 -> "Sesi Anda telah berakhir. Silakan login kembali."
        403 -> "Anda tidak memiliki izin untuk mengakses fitur ini."
        404 -> "Data tidak ditemukan."
        409 -> "Terjadi konflik data pada server."
        in 500..599 -> "Terjadi gangguan pada server ($statusCode). Coba lagi beberapa saat."
        else -> "Permintaan gagal dengan kode status $statusCode."
    }
}