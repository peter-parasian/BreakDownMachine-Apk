package com.example.myapplication.feature.workflow.ui

import com.example.myapplication.core.common.AppConstants
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun validateDateRange(from: LocalDate, to: LocalDate): String? {
    val totalDays = ChronoUnit.DAYS.between(from, to) + 1
    return when {
        from.isAfter(to) -> "Tanggal mulai tidak boleh melebihi tanggal akhir."
        totalDays > AppConstants.MAX_LIST_RANGE_DAYS ->
            "Rentang tanggal maksimal adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari."
        else -> null
    }
}

internal fun validateKytFields(
    technicianIds: List<Int>,
    analysis: String,
    action: String,
    prepareProcess: String,
    preparePrediction: String,
    prepareControl: String,
    mainProcess: String,
    mainPrediction: String,
    mainControl: String,
    confirmProcess: String,
    confirmPrediction: String,
    confirmControl: String
): String? {
    fun invalidText(v: String) = v.trim().length !in 2..1000
    return when {
        technicianIds.isEmpty() -> "Minimal satu teknisi wajib dipilih."
        invalidText(analysis) -> "Analisis masalah wajib diisi (2–1000 karakter)."
        invalidText(action) -> "Tindakan perbaikan wajib diisi (2–1000 karakter)."
        invalidText(prepareProcess) -> "Tahap Persiapan: Proses wajib diisi (2–1000 karakter)."
        invalidText(preparePrediction) -> "Tahap Persiapan: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(prepareControl) -> "Tahap Persiapan: Pengendalian wajib diisi (2–1000 karakter)."
        invalidText(mainProcess) -> "Tahap Pelaksanaan: Proses wajib diisi (2–1000 karakter)."
        invalidText(mainPrediction) -> "Tahap Pelaksanaan: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(mainControl) -> "Tahap Pelaksanaan: Pengendalian wajib diisi (2–1000 karakter)."
        invalidText(confirmProcess) -> "Tahap Konfirmasi: Proses wajib diisi (2–1000 karakter)."
        invalidText(confirmPrediction) -> "Tahap Konfirmasi: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(confirmControl) -> "Tahap Konfirmasi: Pengendalian wajib diisi (2–1000 karakter)."
        else -> null
    }
}