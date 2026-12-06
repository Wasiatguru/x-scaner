package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FaceAnalysisRepository
import com.example.model.FaceScanResult
import com.example.model.PhysiognomyCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "FaceScanViewModel"

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Loading(val receivedChars: Int = 0) : ScanUiState
    data class Success(val result: FaceScanResult) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class SessionScanEntry(
    val id: Long,
    val result: FaceScanResult,
    val thumbnail: Bitmap?
)

data class FaceScanFormState(
    val selectedBitmap: Bitmap? = null,
    val studentLabel: String = "",
    val observationContext: String = PhysiognomyCatalog.observationContexts.first(),
    val cameraPermissionNotice: String? = null,
    val sessionHistory: List<SessionScanEntry> = emptyList()
)

class FaceScanViewModel(
    private val repository: FaceAnalysisRepository = FaceAnalysisRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(FaceScanFormState())
    val formState: StateFlow<FaceScanFormState> = _formState.asStateFlow()

    fun updateStudentLabel(value: String) {
        _formState.update { it.copy(studentLabel = value.take(48)) }
    }

    fun selectContext(contextLabel: String) {
        _formState.update { it.copy(observationContext = contextLabel) }
    }

    fun setCameraPermissionNotice(message: String?) {
        _formState.update { it.copy(cameraPermissionNotice = message) }
    }

    fun onImageUriSelected(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val decoded = withContext(Dispatchers.IO) {
                    decodeSoftwareBitmap(appContext, uri, maxDimension = 1280)
                }
                if (decoded != null) {
                    _formState.update {
                        it.copy(
                            selectedBitmap = decoded,
                            cameraPermissionNotice = null
                        )
                    }
                    _uiState.value = ScanUiState.Idle
                } else {
                    _uiState.value = ScanUiState.Error("Gagal membaca gambar dari perangkat. Coba pilih foto lain.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode selected image", e)
                _uiState.value = ScanUiState.Error(
                    e.localizedMessage ?: "Tidak dapat memproses file gambar tersebut."
                )
            }
        }
    }

    fun analyzeSelectedFace() {
        val currentForm = _formState.value
        val bitmap = currentForm.selectedBitmap
        if (bitmap == null) {
            _uiState.value = ScanUiState.Error("Pilih atau ambil foto wajah siswa terlebih dahulu.")
            return
        }

        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading(receivedChars = 0)
            try {
                val result = repository.analyzeStudentFace(
                    bitmap = bitmap,
                    studentLabel = currentForm.studentLabel.trim(),
                    observationContext = currentForm.observationContext,
                    onStreamProgress = { chars ->
                        _uiState.value = ScanUiState.Loading(receivedChars = chars)
                    }
                )
                _uiState.value = ScanUiState.Success(result)

                if (result.faceDetected) {
                    val thumb = withContext(Dispatchers.Default) {
                        createThumbnail(bitmap, maxSize = 180)
                    }
                    val entry = SessionScanEntry(
                        id = result.timestampMillis,
                        result = result,
                        thumbnail = thumb
                    )
                    _formState.update { state ->
                        state.copy(
                            sessionHistory = (listOf(entry) + state.sessionHistory).take(8)
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Face scan analysis timed out after fallback attempt", e)
                _uiState.value = ScanUiState.Error(
                    "Waktu analisis habis. Periksa koneksi internet lalu coba kembali."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Face scan analysis failed", e)
                _uiState.value = ScanUiState.Error(
                    e.localizedMessage ?: "Analisis AI gagal diproses. Silakan coba lagi."
                )
            }
        }
    }

    fun loadHistoryEntry(entry: SessionScanEntry) {
        _formState.update {
            it.copy(
                selectedBitmap = entry.thumbnail ?: it.selectedBitmap,
                studentLabel = entry.result.studentLabel,
                observationContext = entry.result.observationContext
            )
        }
        _uiState.value = ScanUiState.Success(entry.result)
    }

    fun clearSessionHistory() {
        _formState.update { it.copy(sessionHistory = emptyList()) }
    }

    fun resetCurrentScan() {
        _formState.update {
            it.copy(
                selectedBitmap = null,
                studentLabel = "",
                cameraPermissionNotice = null
            )
        }
        _uiState.value = ScanUiState.Idle
    }

    private fun decodeSoftwareBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                if (width > maxDimension || height > maxDimension) {
                    val ratio = minOf(
                        maxDimension.toFloat() / width.toFloat(),
                        maxDimension.toFloat() / height.toFloat()
                    )
                    decoder.setTargetSize(
                        (width * ratio).toInt().coerceAtLeast(1),
                        (height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            var inSampleSize = 1
            while (
                boundsOptions.outWidth / inSampleSize > maxDimension ||
                boundsOptions.outHeight / inSampleSize > maxDimension
            ) {
                inSampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }
    }

    private fun createThumbnail(source: Bitmap, maxSize: Int): Bitmap {
        val ratio = minOf(
            maxSize.toFloat() / source.width.toFloat(),
            maxSize.toFloat() / source.height.toFloat()
        )
        if (ratio >= 1f) return source
        return Bitmap.createScaledBitmap(
            source,
            (source.width * ratio).toInt().coerceAtLeast(1),
            (source.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
