package com.maintrak.app.domain.usecase

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ExportDataUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository
) {
    suspend operator fun invoke(): Result<Uri> = runCatching {
        withContext(Dispatchers.IO) {
            val equipment = equipmentRepo.getAllEquipment().first()
            val events = eventRepo.getAllEvents().first()
            buildExcel(equipment, events)
        }
    }

    private fun buildExcel(equipment: List<Equipment>, events: List<MaintenanceEvent>): Uri {
        val workbook = XSSFWorkbook()
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        // ---- Sheet 1: Equipment Master ----
        val eqSheet = workbook.createSheet("Equipment")
        val eqHeaders = listOf("ID", "Name", "Category", "Layer", "Location",
            "Room", "Floor", "Status", "Department", "Reported By",
            "Reported At", "Last Service", "Comment")
        writeHeaderRow(workbook, eqSheet, eqHeaders)
        equipment.forEachIndexed { i, eq ->
            val row = eqSheet.createRow(i + 1)
            row.createCell(0).setCellValue(eq.id)
            row.createCell(1).setCellValue(eq.name)
            row.createCell(2).setCellValue(eq.category.name)
            row.createCell(3).setCellValue(eq.layer.name)
            row.createCell(4).setCellValue(eq.location)
            row.createCell(5).setCellValue(eq.roomNumber ?: "")
            row.createCell(6).setCellValue(eq.floor?.toString() ?: "")
            row.createCell(7).setCellValue(eq.status.name)
            row.createCell(8).setCellValue(eq.department.name)
            row.createCell(9).setCellValue(eq.reportedByUid ?: "")
            row.createCell(10).setCellValue(eq.reportedAt?.let { dateFormat.format(Date(it)) } ?: "")
            row.createCell(11).setCellValue(eq.lastServiceDate?.let { dateFormat.format(Date(it)) } ?: "")
            row.createCell(12).setCellValue(eq.lastKnownComment)
        }
        for (i in eqHeaders.indices) eqSheet.autoSizeColumn(i)

        // ---- Sheet 2: Event Log ----
        val evSheet = workbook.createSheet("Event Log")
        val evHeaders = listOf("Event ID", "Equipment ID", "Type", "Description",
            "Performed By", "Timestamp", "Has Signature", "Image Count")
        writeHeaderRow(workbook, evSheet, evHeaders)
        events.forEachIndexed { i, ev ->
            val row = evSheet.createRow(i + 1)
            row.createCell(0).setCellValue(ev.eventId)
            row.createCell(1).setCellValue(ev.equipmentId)
            row.createCell(2).setCellValue(ev.type.name)
            row.createCell(3).setCellValue(ev.description)
            row.createCell(4).setCellValue(ev.performedByName)
            row.createCell(5).setCellValue(dateFormat.format(Date(ev.timestamp)))
            row.createCell(6).setCellValue(if (ev.signaturePayload != null) "Yes" else "No")
            row.createCell(7).setCellValue(ev.imageUrls.size.toDouble())
        }
        for (i in evHeaders.indices) evSheet.autoSizeColumn(i)

        // ---- Sheet 3: Downtime Analysis ----
        val analyticsSheet = workbook.createSheet("Downtime Analysis")
        val anaHeaders = listOf("Equipment ID", "Equipment Name", "Fault Count",
            "Total Downtime (hrs)", "Avg Resolution Time (hrs)", "Last Fault Date")
        writeHeaderRow(workbook, analyticsSheet, anaHeaders)

        val faultEvents = events.filter { it.type == EventType.FAULT_REPORTED }
        val approvalEvents = events.filter { it.type == EventType.CHIEF_APPROVED }
        val eventsByEquipment = faultEvents.groupBy { it.equipmentId }

        eventsByEquipment.entries.forEachIndexed { i, (eqId, faults) ->
            val eq = equipment.find { it.id == eqId } ?: return@forEachIndexed
            val row = analyticsSheet.createRow(i + 1)
            var totalDowntime = 0L
            faults.forEach { fault ->
                val approval = approvalEvents
                    .filter { it.equipmentId == eqId && it.timestamp > fault.timestamp }
                    .minByOrNull { it.timestamp }
                if (approval != null) totalDowntime += approval.timestamp - fault.timestamp
            }
            val totalHrs = totalDowntime / 3_600_000.0
            val avgHrs = if (faults.isNotEmpty()) totalHrs / faults.size else 0.0
            row.createCell(0).setCellValue(eqId)
            row.createCell(1).setCellValue(eq.name)
            row.createCell(2).setCellValue(faults.size.toDouble())
            row.createCell(3).setCellValue(String.format("%.1f", totalHrs))
            row.createCell(4).setCellValue(String.format("%.1f", avgHrs))
            row.createCell(5).setCellValue(faults.maxByOrNull { it.timestamp }
                ?.let { dateFormat.format(Date(it.timestamp)) } ?: "")
        }
        for (i in anaHeaders.indices) analyticsSheet.autoSizeColumn(i)

        val file = File(context.cacheDir, "maintrak-export-${System.currentTimeMillis()}.xlsx")
        FileOutputStream(file).use { workbook.write(it) }
        workbook.close()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun writeHeaderRow(
        workbook: XSSFWorkbook,
        sheet: org.apache.poi.ss.usermodel.Sheet,
        headers: List<String>
    ) {
        val style = workbook.createCellStyle().apply {
            fillForegroundColor = IndexedColors.DARK_BLUE.index
            setFillPattern(FillPatternType.SOLID_FOREGROUND)
            val font = workbook.createFont().apply {
                bold = true
                color = IndexedColors.WHITE.index
            }
            setFont(font)
        }
        val row = sheet.createRow(0)
        headers.forEachIndexed { i, header ->
            row.createCell(i).apply {
                setCellValue(header)
                cellStyle = style
            }
        }
    }
}
