package com.example.cyclingpacepartner.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclingpacepartner.data.model.LocationPoint
import com.example.cyclingpacepartner.data.model.Session
import com.example.cyclingpacepartner.data.repository.SessionRepository
import com.example.cyclingpacepartner.export.CsvExporter
import com.example.cyclingpacepartner.export.GpxExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class SessionDetailState(
    val session: Session? = null,
    val locationPoints: List<LocationPoint> = emptyList(),
    val isLoading: Boolean = true,
    val exportStatus: ExportStatus = ExportStatus.Idle
)

sealed class ExportStatus {
    data object Idle : ExportStatus()
    data object Exporting : ExportStatus()
    data class Success(val uri: Uri, val mimeType: String) : ExportStatus()
    data class Error(val message: String) : ExportStatus()
}

@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionRepository: SessionRepository,
    private val gpxExporter: GpxExporter,
    private val csvExporter: CsvExporter,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val sessionId: Long = savedStateHandle.get<Long>("sessionId") ?: -1

    private val _state = MutableStateFlow(SessionDetailState())
    val state: StateFlow<SessionDetailState> = _state.asStateFlow()

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            val session = sessionRepository.getSession(sessionId)
            val points = sessionRepository.getLocationPoints(sessionId)

            _state.value = _state.value.copy(
                session = session,
                locationPoints = points,
                isLoading = false
            )
        }
    }

    fun exportAsGpx() {
        val session = _state.value.session ?: return
        val points = _state.value.locationPoints

        viewModelScope.launch {
            _state.value = _state.value.copy(exportStatus = ExportStatus.Exporting)

            try {
                val fileName = "ride_${session.id}_${System.currentTimeMillis()}.gpx"
                val file = File(context.cacheDir, fileName)

                gpxExporter.export(session, points, file)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                _state.value = _state.value.copy(
                    exportStatus = ExportStatus.Success(uri, "application/gpx+xml")
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    exportStatus = ExportStatus.Error(e.message ?: "Export failed")
                )
            }
        }
    }

    fun exportAsCsv() {
        val session = _state.value.session ?: return
        val points = _state.value.locationPoints

        viewModelScope.launch {
            _state.value = _state.value.copy(exportStatus = ExportStatus.Exporting)

            try {
                val fileName = "ride_${session.id}_${System.currentTimeMillis()}.csv"
                val file = File(context.cacheDir, fileName)

                csvExporter.export(session, points, file)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                _state.value = _state.value.copy(
                    exportStatus = ExportStatus.Success(uri, "text/csv")
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    exportStatus = ExportStatus.Error(e.message ?: "Export failed")
                )
            }
        }
    }

    fun resetExportStatus() {
        _state.value = _state.value.copy(exportStatus = ExportStatus.Idle)
    }

    fun createShareIntent(uri: Uri, mimeType: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
