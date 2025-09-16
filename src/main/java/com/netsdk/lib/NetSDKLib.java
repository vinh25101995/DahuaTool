package com.netsdk.lib;

import com.sun.jna.*;
import com.sun.jna.ptr.*;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public interface NetSDKLib extends Library {
    NetSDKLib NETSDK_INSTANCE = Native.load(LibraryLoad.getLoadLibrary("dhnetsdk"), NetSDKLib.class);

    NetSDKLib CONFIG_INSTANCE = Native.load(LibraryLoad.getLoadLibrary("dhconfigsdk"), NetSDKLib.class);

    class LLong extends IntegerType {
        private static final long serialVersionUID = 1L;

        /** Size of a native long, in bytes. */
        public static int size;
        static {
            size = Native.LONG_SIZE;
            if (Utils.getOsPrefix().equalsIgnoreCase("linux-amd64")
                    || Utils.getOsPrefix().equalsIgnoreCase("win32-amd64")
                    || Utils.getOsPrefix().equalsIgnoreCase("mac-64")) {
                size = 8;
            } else if (Utils.getOsPrefix().equalsIgnoreCase("linux-i386")
                    || Utils.getOsPrefix().equalsIgnoreCase("win32-x86")) {
                size = 4;
            }
        }

        /** Create a zero-valued LLong. */
        public LLong() {
            this(0);
        }

        /** Create a LLong with the given value. */
        public LLong(long value) {
            super(size, value);
        }
    }


    public static class SdkStructure extends Structure {
        @Override
        protected  List<String> getFieldOrder(){
            List<String> fieldOrderList = new ArrayList<String>();
            for (Class<?> cls = getClass();
                 !cls.equals(SdkStructure.class);
                 cls = cls.getSuperclass()) {
                Field[] fields = cls.getDeclaredFields();
                int modifiers;
                for (Field field : fields) {
                    modifiers = field.getModifiers();
                    if (Modifier.isStatic(modifiers) || !Modifier.isPublic(modifiers)) {
                        continue;
                    }
                    fieldOrderList.add(field.getName());
                }
            }
            //            System.out.println(fieldOrderList);

            return fieldOrderList;
        }

        @Override
        public int fieldOffset(String name){
            return super.fieldOffset(name);
        }
    }

    public static final int MAX_LOG_PATH_LEN                    = 260;          // 日志路径名最大长度
    public static final int NET_SERIALNO_LEN                    = 48;           // 设备序列号字符长度
    public static final int NET_MAX_DISKNUM                     = 256;          // 最大硬盘个数


    public static final int NET_DEVSTATE_DISK                   = 0x0004;       // 查询硬盘信息


    public static class NET_TIME extends SdkStructure {
        public int              dwYear;                               // 年
        public int              dwMonth;                              // 月
        public int              dwDay;                                // 日
        public int              dwHour;                               // 时
        public int              dwMinute;                             // 分
        public int              dwSecond;                             // 秒

        public NET_TIME() {
            this.dwYear = 0;
            this.dwMonth = 0;
            this.dwDay = 0;
            this.dwHour = 0;
            this.dwMinute = 0;
            this.dwSecond = 0;
        }

        public void setTime(int year, int month, int day, int hour, int minute, int second) {
            this.dwYear = year;
            this.dwMonth = month;
            this.dwDay = day;
            this.dwHour = hour;
            this.dwMinute = minute;
            this.dwSecond = second;
        }

        public NET_TIME(NET_TIME other) {
            this.dwYear = other.dwYear;
            this.dwMonth = other.dwMonth;
            this.dwDay = other.dwDay;
            this.dwHour = other.dwHour;
            this.dwMinute = other.dwMinute;
            this.dwSecond = other.dwSecond;
        }

        public String toStringTime() {
            return  String.format("%02d/%02d/%02d %02d:%02d:%02d", dwYear, dwMonth, dwDay, dwHour, dwMinute, dwSecond);
        }

        public String toStringTimeEx() {
            return  String.format("%02d-%02d-%02d %02d:%02d:%02d", dwYear, dwMonth, dwDay, dwHour, dwMinute, dwSecond);
        }

        public String toString() {
            return String.format("%02d%02d%02d%02d%02d%02d", dwYear, dwMonth, dwDay, dwHour, dwMinute, dwSecond);
        }
    }

    public static class NET_RECORDFILE_INFO extends SdkStructure {
        public int              ch;                                   // 通道号
        public byte[]           filename = new byte[124];             // 文件名
        public int              framenum;                             // 文件总帧数
        public int              size;                                 // 文件长度
        public NET_TIME         starttime = new NET_TIME();           // 开始时间
        public NET_TIME         endtime = new NET_TIME();             // 结束时间
        public int              driveno;                              // 磁盘号(区分网络录像和本地录像的类型,0－127表示本地录像,其中64表示光盘1,128表示网络录像)
        public int              startcluster;                         // 起始簇号
        public byte             nRecordFileType;                      // 录象文件类型  0：普通录象；1：报警录象；2：移动检测；3：卡号录象；4：图片, 5: 智能录像,255:所有录像
        public byte             bImportantRecID;                      // 0:普通录像 1:重要录像
        public byte             bHint;                                // 文件定位索引(nRecordFileType==4<图片>时,bImportantRecID<<8 +bHint ,组成图片定位索引 )
        public byte             bRecType;                             // 0-主码流录像 1-辅码1流录像 2-辅码流2 3-辅码流3录像

        public static class ByValue extends NET_RECORDFILE_INFO implements SdkStructure.ByValue { }
    }


    public static class NET_PARAM extends SdkStructure
    {
        public int              nWaittime;                            // 等待超时时间(毫秒为单位)，为0默认5000ms
        public int              nConnectTime;                         // 连接超时时间(毫秒为单位)，为0默认1500ms
        public int              nConnectTryNum;                       // 连接尝试次数，为0默认1次
        public int              nSubConnectSpaceTime;                 // 子连接之间的等待时间(毫秒为单位)，为0默认10ms
        public int              nGetDevInfoTime;                      // 获取设备信息超时时间，为0默认1000ms
        public int              nConnectBufSize;                      // 每个连接接收数据缓冲大小(字节为单位)，为0默认250*1024
        public int              nGetConnInfoTime;                     // 获取子连接信息超时时间(毫秒为单位)，为0默认1000ms
        public int              nSearchRecordTime;                    // 按时间查询录像文件的超时时间(毫秒为单位),为0默认为3000ms
        public int              nsubDisconnetTime;                    // 检测子链接断线等待时间(毫秒为单位)，为0默认为60000ms
        public byte             byNetType;                            // 网络类型, 0-LAN, 1-WAN
        public byte             byPlaybackBufSize;                    // 回放数据接收缓冲大小（M为单位），为0默认为4M
        public byte             bDetectDisconnTime;                   // 心跳检测断线时间(单位为秒),为0默认为60s,最小时间为2s
        public byte             bKeepLifeInterval;                    // 心跳包发送间隔(单位为秒),为0默认为10s,最小间隔为2s
        public int              nPicBufSize;                          // 实时图片接收缓冲大小（字节为单位），为0默认为2*1024*1024
        public short            wBSIDLowPowerSubDisconnTime;          //BSID低功耗子链接心跳检测断线时间(单位为秒), 为0默认为60s, 最小时间为2s
        public byte[]           bReserved = new byte[2];              // 保留字段字段
    }

    public interface fDisConnect extends Callback {
        public void invoke(LLong lLoginID,String pchDVRIP,int nDVRPort,Pointer dwUser);
    }

    public static class LOG_SET_PRINT_INFO extends SdkStructure
    {
        public int              dwSize;
        public int              bSetFilePath;                         //是否重设日志路径, BOOL类型，取值0或1
        public byte[]           szLogFilePath = new byte[MAX_LOG_PATH_LEN]; //日志路径(默认"./sdk_log/sdk_log.log")
        public int              bSetFileSize;                         //是否重设日志文件大小, BOOL类型，取值0或1
        public int              nFileSize;                            //每个日志文件的大小(默认大小10240),单位:比特, 类型为unsigned int
        public int              bSetFileNum;                          //是否重设日志文件个数, BOOL类型，取值0或1
        public int              nFileNum;                             //绕接日志文件个数(默认大小10), 类型为unsigned int
        public int              bSetPrintStrategy;                    //是否重设日志打印输出策略, BOOL类型，取值0或1
        public int              nPrintStrategy;                       //日志输出策略,0:输出到文件(默认); 1:输出到窗口, 类型为unsigned int
        public byte[]           byReserved = new byte[4];             // 字节对齐
        public Pointer          cbSDKLogCallBack;                     // 日志回调，需要将sdk日志回调出来时设置，默认为NULL
        public Pointer          dwUser;                               // 用户数据

        public LOG_SET_PRINT_INFO()
        {
            this.dwSize = this.size();
        }
    }

    public static class NET_IN_LOGIN_WITH_HIGHLEVEL_SECURITY extends SdkStructure
    {
        public int              dwSize;                               // 结构体大小
        public byte[]           szIP = new byte[64];                  // IP
        public int              nPort;                                // 端口
        public byte[]           szUserName = new byte[64];            // 用户名
        public byte[]           szPassword = new byte[64];            // 密码
        public int              emSpecCap;                            // 登录模式
        public byte[]           byReserved = new byte[4];             // 字节对齐
        public Pointer          pCapParam;                            // 见 CLIENT_LoginEx 接口 pCapParam 与 nSpecCap 关系
        public int              emTLSCap;                             //登录的TLS模式，参考EM_LOGIN_TLS_TYPE，目前仅支持EM_LOGIN_SPEC_CAP_TCP，EM_LOGIN_SPEC_CAP_SERVER_CONN 模式下的 tls登陆
        public byte[]           szLocalIP = new byte[64];             //本地ip

        public NET_IN_LOGIN_WITH_HIGHLEVEL_SECURITY()
        {
            this.dwSize = this.size();
        }// 此结构体大小
    }

    public static class NET_OUT_LOGIN_WITH_HIGHLEVEL_SECURITY extends SdkStructure
    {
        public int              dwSize;                               // 结构体大小
        public NET_DEVICEINFO_Ex stuDeviceInfo;                       // 设备信息
        public int              nError;                               // 错误码，见 CLIENT_Login 接口错误码
        public byte[]           byReserved = new byte[132];           // 预留字段

        public NET_OUT_LOGIN_WITH_HIGHLEVEL_SECURITY()
        {
            this.dwSize = this.size();
        }// 此结构体大小
    }




    // 设备信息扩展///////////////////////////////////////////////////
    public static class NET_DEVICEINFO_Ex extends SdkStructure {
        public byte[]           sSerialNumber = new byte[NET_SERIALNO_LEN]; // 序列号
        public int              byAlarmInPortNum;                     // DVR报警输入个数
        public int              byAlarmOutPortNum;                    // DVR报警输出个数
        public int              byDiskNum;                            // DVR硬盘个数
        public int              byDVRType;                            // DVR类型,见枚举NET_DEVICE_TYPE
        public int              byChanNum;                            // DVR通道个数
        public byte             byLimitLoginTime;                     // 在线超时时间,为0表示不限制登陆,非0表示限制的分钟数
        public byte             byLeftLogTimes;                       // 当登陆失败原因为密码错误时,通过此参数通知用户,剩余登陆次数,为0时表示此参数无效
        public byte[]           bReserved = new byte[2];              // 保留字节,字节对齐
        public int              byLockLeftTime;                       // 当登陆失败,用户解锁剩余时间（秒数）, -1表示设备未设置该参数
        public byte[]           Reserved = new byte[4];               // 保留
        public int              nNTlsPort;                            //国密TLS登录端口,仅登录错误码为24时有效
        public byte[]           Reserved2 = new byte[16];             //保留
    }

    public static class NET_IN_DELETECFG extends SdkStructure
    {
        public int              dwSize;                               // 结构体大小
        public String           szCommand;                            // 配置命令

        public NET_IN_DELETECFG() {
            this.dwSize = this.size();
        }
    }

    public static class NET_OUT_DELETECFG extends SdkStructure
    {
        public int              dwSize;                               // 结构体大小
        public int              nError;                               // 设备返回的错误码
        public int              nRestart;                             // 设备是否重启
        public int              dwOptionMask;                         // 选项 具体见枚举 NET_EM_CONFIGOPTION

        public NET_OUT_DELETECFG() {
            this.dwSize = this.size();
        }
    }


    public interface fHaveReConnect extends Callback {
        public void invoke(LLong lLoginID,String pchDVRIP,int nDVRPort,Pointer dwUser);
    }

    public static class NET_PARTITION_STATE extends SdkStructure
    {
        public int              dwSize;
        public int              nStatus;                              // 分区状态,0-正常,1-错误
        public double           dbTotalSize;                          // 分区总容量,字节为单位
        public double           dbRemainSize;                         // 剩余容量,字节为单位

        public NET_PARTITION_STATE() {
            this.dwSize = this.size();
        }
    }

    public static class NET_DEV_DISKSTATE extends SdkStructure
    {
        public int              dwVolume;                             // 硬盘的容量, 单位MB(B表示字节)
        public int              dwFreeSpace;                          // 硬盘的剩余空间, 单位MB(B表示字节)
        public byte             dwStatus;                             // 高四位的值表示硬盘类型,具体见枚举类型EM_DISK_TYPE；低四位的值表示硬盘的状态,0-休眠,1-活动,2-故障等；将DWORD拆成四个BYTE
        public byte             bDiskNum;                             // 硬盘号
        public byte             bSubareaNum;                          // 分区号
        public byte             bSignal;                              // 标识,0为本地 1为远程
    }

    public static class NET_DEV_HARDDISK_STATE extends SdkStructure
    {
        public int              dwDiskNum;                            // 个数
        public NET_DEV_DISKSTATE[] stDisks = new NET_DEV_DISKSTATE[NET_MAX_DISKNUM]; // 硬盘或分区信息

        public NET_DEV_HARDDISK_STATE() {
            for(int i = 0; i < NET_MAX_DISKNUM; i++) {
                stDisks[i] = new NET_DEV_DISKSTATE();
            }
        }
    }

    public boolean CLIENT_Init(Callback cbDisConnect,Pointer dwUser);

    public boolean CLIENT_Logout(LLong lLoginID);


    //  JNA直接调用方法定义，SDK退出清理
    public void CLIENT_Cleanup();

    //  JNA直接调用方法定义，设置断线重连成功回调函数，设置后SDK内部断线自动重连, fHaveReConnect 回调
    public void CLIENT_SetAutoReconnect(Callback cbAutoConnect,Pointer dwUser);

    // 返回函数执行失败代码
    public int CLIENT_GetLastError();

    // 设置连接设备超时时间和尝试次数
    public void CLIENT_SetConnectTime(int nWaitTime,int nTryTimes);

    // 设置登陆网络环境
    public void CLIENT_SetNetworkParam(NET_PARAM pNetParam);

    public boolean CLIENT_LogOpen(LOG_SET_PRINT_INFO pstLogPrintInfo);

    public boolean CLIENT_GetNewDevConfig(LLong lLoginID,String szCommand,int nChannelID,byte[] szOutBuffer,int dwOutBufferSize,IntByReference error,int waiitime,Pointer pReserved);

    // 设置配置
    public boolean CLIENT_SetNewDevConfig(LLong lLoginID,String szCommand,int nChannelID,byte[] szInBuffer,int dwInBufferSize,IntByReference error,IntByReference restart,int waittime);


    public boolean CLIENT_PacketData(String szCommand,Pointer lpInBuffer,int dwInBufferSize,byte[] szOutBuffer,int dwOutBufferSize);

    // 删除配置接口(Json格式)
    public boolean CLIENT_DeleteDevConfig(LLong lLoginID,NET_IN_DELETECFG pInParam,NET_OUT_DELETECFG pOutParam,int waittime);

    public boolean CLIENT_ParseData(String szCommand,byte[] szInBuffer,Pointer lpOutBuffer,int dwOutBufferSize,Pointer pReserved);

    public LLong CLIENT_LoginWithHighLevelSecurity(NET_IN_LOGIN_WITH_HIGHLEVEL_SECURITY pstInParam,NET_OUT_LOGIN_WITH_HIGHLEVEL_SECURITY pstOutParam);
    public boolean CLIENT_LogClose();
    public boolean CLIENT_QueryRecordFile(LLong lLoginID,int nChannelId,int nRecordFileType,NET_TIME tmStart,NET_TIME tmEnd,String pchCardid,NET_RECORDFILE_INFO[] stFileInfo,int maxlen,IntByReference filecount,int waittime,boolean bTime);

    // NET_RECORDFILE_INFO[] stFileInfo Pointer 版本
    public boolean CLIENT_QueryRecordFile(LLong lLoginID,int nChannelId,int nRecordFileType,NET_TIME tmStart,NET_TIME tmEnd,String pchCardid,Pointer pFileInfo,int maxlen,IntByReference filecount,int waittime,boolean bTime);

    public boolean CLIENT_QueryDevState(LLong lLoginID,int nType,Pointer pBuf,int nBufLen,IntByReference pRetLen,int waittime);

    // 查询时间段内是否有录像文件   bResult输出参数，true有录像，false没录像
    public boolean CLIENT_QueryRecordTime(LLong lLoginID,int nChannelId,int nRecordFileType,NET_TIME tmStart,NET_TIME tmEnd,String pchCardid,IntByReference bResult,int waittime);
}
