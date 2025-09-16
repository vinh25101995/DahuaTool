package com.netsdk;


import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.util.CellRangeAddress;

import java.util.List;

public class DvrReportWriter {
    static void writeInfoExcel(String outPath, List<Main.Info> infos) throws Exception {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sh = wb.createSheet("DVR Usage");
            String[] cols = {"SN", "ERROR CODE", "Total (GiB)", "Free (GiB)", "Used (GiB)", "Channel", "Error", "Duration (s)", "Used (Bytes)", "Used (GiB)"};

            CellStyle h = wb.createCellStyle();
            Font hf = wb.createFont(); hf.setBold(true); h.setFont(hf);
            h.setAlignment(HorizontalAlignment.CENTER); h.setVerticalAlignment(VerticalAlignment.CENTER);
            h.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex()); h.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle center = wb.createCellStyle();
            center.setAlignment(HorizontalAlignment.CENTER); center.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle right = wb.createCellStyle();
            right.setAlignment(HorizontalAlignment.RIGHT); right.setVerticalAlignment(VerticalAlignment.CENTER);

            // header
            Row r0 = sh.createRow(0);
            for (int i = 0; i < cols.length; i++) { Cell c = r0.createCell(i); c.setCellValue(cols[i]); c.setCellStyle(h); }

            int row = 1;
            for (Main.Info inf : infos) {
                List<Main.ChannelInfo> list = inf.channelInfoList.isEmpty()
                        ? java.util.Collections.singletonList(new Main.ChannelInfo()) // placeholder
                        : inf.channelInfoList;

                int start = row;
                for (Main.ChannelInfo ch : list) {
                    Row r = sh.createRow(row++);
                    int rowNum = 0;
                    // DVR columns (to be merged)
                    r.createCell(rowNum++).setCellValue(nvl(inf.sn));
                    r.createCell(rowNum++).setCellValue(nvl(String.valueOf(inf.errorCode)));
                    r.createCell(rowNum++).setCellValue(round2(inf.totalGB));
                    r.createCell(rowNum++).setCellValue(round2(inf.freeGB));
                    r.createCell(rowNum++).setCellValue(round2(inf.usedGB));

                    // Channel columns
                    if (ch.channelNo == 0 && inf.channelInfoList.isEmpty()) {
                        // placeholder
                        r.createCell(rowNum++).setCellValue("N/A");
                        r.createCell(rowNum++).setCellValue("N/A");
                        r.createCell(rowNum++).setCellValue("");
                        r.createCell(rowNum++).setCellValue("");
                        r.createCell(rowNum++).setCellValue("");
                    } else {
                        Cell cCh = r.createCell(rowNum++); cCh.setCellValue(ch.channelNo); cCh.setCellStyle(center);
                        Cell cErr = r.createCell(rowNum++); cErr.setCellValue(ch.sucess); cErr.setCellStyle(center);
                        Cell cDur = r.createCell(rowNum++); cDur.setCellValue(ch.totalDurationSeconds); cDur.setCellStyle(right);
                        Cell cB   = r.createCell(rowNum++); cB.setCellValue(ch.totalBytesUsed); cB.setCellStyle(right);
                        Cell cGiB = r.createCell(rowNum++); cGiB.setCellValue(round2(ch.totalGBUsed)); cGiB.setCellStyle(right);
                    }
                }
                int end = row - 1;
                if (end > start) {
                    for (int col = 0; col <= 4; col++) sh.addMergedRegion(new CellRangeAddress(start, end, col, col));
                    for (int rr = start; rr <= end; rr++) {
                        for (int col = 0; col <= 4; col++) {
                            Cell cell = sh.getRow(rr).getCell(col);
                            if (cell != null) cell.setCellStyle(center);
                        }
                    }
                }
            }
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outPath)) { wb.write(fos); }
        }
    }

    static String nvl(String s) { return s == null ? "" : s; }

    static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
