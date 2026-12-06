package vn.samsungautomation

import android.content.Context
import android.os.Build
import android.provider.Settings

/** Only reads the observed key on the tested device/software combination. */
class ReadOnlyRecordBackend(private val context:Context):CallSettingBackend {
    override val name="Settings.System · chỉ đọc"
    @Suppress("DEPRECATION")
    private fun version(p:String)=try{context.packageManager.getPackageInfo(p,0).versionName.orEmpty()}catch(_:Exception){""}
    private fun supported()=RecordWriteGate.supported(Build.MANUFACTURER,Build.MODEL,Build.VERSION.SDK_INT,version("com.samsung.android.dialer"),version("com.samsung.android.app.telephonyui"))
    override fun health():Capability=if(supported())Capability(true,false,"Cấu hình đã quan sát được khóa đọc; chưa hỗ trợ ghi") else Capability(false,false,"Model hoặc phiên bản Phone chưa được xác minh")
    override fun read():ReadResult{
        if(!supported())return ReadResult.Failure("Cấu hình thiết bị đã đổi hoặc chưa hỗ trợ")
        return try{
            val value=RecordWriteGate.parse(Settings.System.getString(context.contentResolver,RecordWriteGate.KEY))
            if(value==null)ReadResult.Failure("Không đọc được giá trị 0/1 hiện có",true) else ReadResult.Value(value)
        }catch(_:SecurityException){ReadResult.Failure("Android từ chối đọc cài đặt")}
        catch(_:Exception){ReadResult.Failure("Lỗi đọc Settings.System",true)}
    }
    override fun write(value:Boolean)=WriteResult.Failure("Bản này chỉ đọc; không ghi cài đặt")
}
