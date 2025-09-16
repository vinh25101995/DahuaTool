package com.netsdk.module;

import com.netsdk.lib.NetSDKLib;
import com.netsdk.lib.NetSDKLib.LLong;
import com.netsdk.lib.ToolKits;

import com.netsdk.lib.Utils;
import com.sun.jna.ptr.IntByReference;

import java.time.LocalDateTime;

import static com.netsdk.lib.NetSDKLib.NET_DEVSTATE_DISK;

public class QueryModule {
    // 查找录像文件
    public static boolean queryRecordFile(LLong m_hLoginHandle,
                                          int nChannelId,
                                          NetSDKLib.NET_TIME stTimeStart,
                                          NetSDKLib.NET_TIME stTimeEnd,
                                          NetSDKLib.NET_RECORDFILE_INFO[] stFileInfo,
                                          IntByReference nFindCount) {
        // RecordFileType 录像类型 0:所有录像  1:外部报警  2:动态监测报警  3:所有报警  4:卡号查询   5:组合条件查询
        // 6:录像位置与偏移量长度   8:按卡号查询图片(目前仅HB-U和NVS特殊型号的设备支持)  9:查询图片(目前仅HB-U和NVS特殊型号的设备支持)
        // 10:按字段查询    15:返回网络数据结构(金桥网吧)  16:查询所有透明串数据录像文件
        int nRecordFileType = 0;
        boolean bRet = LoginModule.netsdk.CLIENT_QueryRecordFile(m_hLoginHandle, nChannelId,
                nRecordFileType, stTimeStart, stTimeEnd, null, stFileInfo,
                stFileInfo.length * stFileInfo[0].size(), nFindCount, 5000, false);

        if(bRet) {
            System.out.println("QueryRecordFile  Succeed! \n" + "查询到的视频个数：" + nFindCount.getValue());
        } else {
            System.err.println("QueryRecordFile channel id " + nChannelId +" Failed!" + ToolKits.getErrorCodePrint() + " \n");
            return false;
        }
        return true;
    }

    public static StorageSummary queryTotalStorage(NetSDKLib.LLong login) {
        StorageSummary sum = new StorageSummary();

        // Ưu tiên thử DISK (HDD trên NVR)
        NetSDKLib.NET_DEV_HARDDISK_STATE diskState = new NetSDKLib.NET_DEV_HARDDISK_STATE();
        IntByReference ret = new IntByReference();

        boolean ok = LoginModule.netsdk.CLIENT_QueryDevState(
                login,
                NET_DEVSTATE_DISK,     // <--- kiểm tra hằng số này trong binding
                diskState.getPointer(),
                diskState.size(),
                ret,
                3000
        );

        if (ok) {
            diskState.read(); // copy từ native vào field
            for (int i = 0; i < diskState.dwDiskNum; i++) {
                NetSDKLib.NET_DEV_DISKSTATE d = diskState.stDisks[i];
                sum.totalMB += (d.dwVolume & 0xFFFFFFFFL);
                sum.freeMB  += (d.dwFreeSpace  & 0xFFFFFFFFL);
            }
            return sum;
        }
        throw new RuntimeException("Thiết bị không trả về thông tin lưu trữ bằng các trạng thái hỗ trợ trong SDK của bạn.");
    }



    public static class StorageSummary {
        public long totalMB;
        public long freeMB;
        public long usedMB() { return totalMB - freeMB; }
    }



}
