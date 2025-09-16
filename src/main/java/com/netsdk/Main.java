package com.netsdk;

import com.netsdk.common.DefaultDisConnect;
import com.netsdk.common.DefaultHaveReconnect;
import com.netsdk.lib.NetSDKLib;
import com.netsdk.lib.ToolKits;
import com.netsdk.lib.Utils;
import com.netsdk.module.LoginModule;
import com.netsdk.module.QueryModule;
import com.sun.jna.ptr.IntByReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


import java.io.FileInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.*;

public class Main {

    private static final Logger log = LogManager.getLogger(Main.class);

    public static void main(String[] args) {
        int start = Integer.valueOf(args[0]);
        int limit = 50;
        int from = start * limit;
        int end = from + limit -1;
        List<Dvr> dvrs = getFromFile(from, end);

        BlockingQueue<Info> infos = new LinkedBlockingQueue<>();

        LoginModule.init(DefaultDisConnect.GetInstance(), DefaultHaveReconnect.getINSTANCE());

        int threads = limit;
        CompletableFuture<String> f1 = CompletableFuture.supplyAsync(() -> "Hello");

        ExecutorService pool = Executors.newFixedThreadPool(threads);

        int n = dvrs.size();
        CountDownLatch done = new CountDownLatch(n);
        try {
            for (Dvr dvr : dvrs) {
                pool.submit(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Info info = query(dvr); // trả về Info của dvr
                            infos.add(info);
                        } catch (Throwable t) {
                            log.error("Query dvr {} error {}", dvr.sn, t);
                        } finally {
                            done.countDown();
                        }
                    }
                });
            }
            done.await();
            DvrReportWriter.writeInfoExcel("dvr_report_" + start + ".xlsx", new ArrayList<>(infos));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            log.error(e);
        } catch (Exception e) {
            log.error(e);
            throw new RuntimeException(e);
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
            // Cleanup SDK đúng 1 lần khi thoát
            LoginModule.cleanup();
        }
    }

    private static List<Dvr> getFromFile(int start, int end) {
        List<Dvr> dvrs = readExcel("data.xlsx");
        return dvrs.subList(start, Math.min(end, dvrs.size()));
    }

    public static List<Dvr> readExcel(String filePath) {
        List<Dvr> dvrs = new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> iterator = sheet.iterator();

            // Bỏ qua header (giả sử row 0 là header)
            if (iterator.hasNext()) iterator.next();

            while (iterator.hasNext()) {
                int cellNNo = 0;
                Row row = iterator.next();
                Dvr dvr = new Dvr();
                dvr.username = row.getCell(cellNNo++).getStringCellValue().trim();
                dvr.password = row.getCell(cellNNo++).getStringCellValue().trim();
                dvr.publicIp = row.getCell(cellNNo++).getStringCellValue().trim();
                dvr.port = (int) row.getCell(cellNNo++).getNumericCellValue();
                dvr.sn =  row.getCell(cellNNo).getStringCellValue().trim();
                dvrs.add(dvr);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return dvrs;
    }

    public static Info query(Dvr dvr) {
        NetSDKLib.NET_DEVICEINFO_Ex deviceinfoEx = new NetSDKLib.NET_DEVICEINFO_Ex();
        Info result = new Info();
        result.sn = dvr.sn;
        NetSDKLib.LLong m_hLoginHandle = LoginModule.login(dvr.publicIp, dvr.port, dvr.username, dvr.password, deviceinfoEx);
        if (m_hLoginHandle.longValue() == 0) {
            result.errorCode = LoginModule.netsdk.CLIENT_GetLastError();
            return result;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusDays(180);
        for(int channelNo = 0; channelNo <= deviceinfoEx.byChanNum; channelNo++) {
            ChannelInfo channelInfo = new ChannelInfo();
            channelInfo.channelNo = channelNo;
            NetSDKLib.NET_RECORDFILE_INFO[] stFileInfo = (NetSDKLib.NET_RECORDFILE_INFO[])new NetSDKLib.NET_RECORDFILE_INFO().toArray(2000);
            IntByReference nFindCount = new IntByReference(0);
            channelInfo.sucess = QueryModule.queryRecordFile(m_hLoginHandle, channelNo, Utils.toNetTime(from), Utils.toNetTime(now), stFileInfo, nFindCount);
            if(!channelInfo.sucess) {
                result.channelInfoList.add(channelInfo);
                continue;
            }
            long totalDurationSeconds = 0;
            long totalBytes = 0L;

            for (int i = 0; i < nFindCount.getValue(); i++) {
                NetSDKLib.NET_RECORDFILE_INFO info = stFileInfo[i];
                // convert start và end sang java.time.LocalDateTime
                LocalDateTime start = Utils.toLocalDateTime(info.starttime);
                LocalDateTime end   = Utils.toLocalDateTime(info.endtime);
                long duration = java.time.Duration.between(start, end).getSeconds();
                totalDurationSeconds += duration;
                long fileBytes = Integer.toUnsignedLong(info.size); // bytes
                if (fileBytes > 0) {
                    totalBytes += fileBytes;
                }
            }

            channelInfo.totalDurationSeconds = totalDurationSeconds;
            channelInfo.totalBytesUsed = totalBytes;
            channelInfo.totalGBUsed = totalBytes / (1024.0 * 1024);
            result.channelInfoList.add(channelInfo);
            System.out.printf("Channel : %d  Used: %.2f GB", channelNo, channelInfo.totalGBUsed);
        }

        QueryModule.StorageSummary s = QueryModule.queryTotalStorage(m_hLoginHandle);
        result.totalGB = s.totalMB / 1024.0;
        result.freeGB = s.freeMB / 1024.0;
        result.usedGB = s.usedMB() / 1024.0;
        System.out.printf("Total: %.2f TB | Used: %.2f TB | Free: %.2f TB%n",
                s.totalMB / 1024.0 / 1024.0,
                s.usedMB() / 1024.0 / 1024.0,
                s.freeMB / 1024.0 / 1024.0);

        if (m_hLoginHandle.longValue() != 0) {
            LoginModule.logout(m_hLoginHandle);
        }
        return result;
    }


    static class Info {
        public String sn;

        public int errorCode;

        public double totalGB;

        public double freeGB;

        public double usedGB;

        public List<ChannelInfo> channelInfoList = new ArrayList<>();
    }

    static class ChannelInfo {
        int channelNo;

        public long totalDurationSeconds = 0;

        public long totalBytesUsed;

        public double totalGBUsed;

        public boolean sucess;
    }

    static class Dvr {
        public String sn;

        public String publicIp;

        public Integer port;

        public String username;

        public String password;
    }


}