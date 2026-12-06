package vn.samsungautomation

data class Capability(val canRead:Boolean,val canWrite:Boolean,val message:String,val retryable:Boolean=false)
sealed interface ReadResult {
    data class Value(val enabled:Boolean):ReadResult
    data class Failure(val message:String,val retryable:Boolean=false):ReadResult
}
sealed interface WriteResult {
    object Accepted:WriteResult
    data class Failure(val message:String,val retryable:Boolean=false):WriteResult
}
interface CallSettingBackend {
    val name:String
    fun health():Capability
    fun read():ReadResult
    fun write(value:Boolean):WriteResult
}
/** No known, authorized, verified Samsung interface for this switch yet.
 * Do not pretend a generic setting key is Samsung Phone's actual state. */
object UnverifiedRecordBackend:CallSettingBackend {
    override val name="Chưa xác minh"
    override fun health()=Capability(false,false,"Auto record calls chưa có backend trực tiếp được xác minh")
    override fun read()=ReadResult.Failure(health().message)
    override fun write(value:Boolean)=WriteResult.Failure(health().message)
}
object BackendRegistry {
    fun recordCalls(context:android.content.Context):CallSettingBackend=ReadOnlyRecordBackend(context.applicationContext)
}
/** Pure backend orchestration; no UI, Android activity, accessibility, or shell. */
object BackgroundEngine {
    fun check(backend:CallSettingBackend,desired:Boolean,apply:Boolean,valid:()->Boolean={true}):CheckResult {
        fun result(actual:Boolean?,after:Boolean?,status:String,error:Boolean=false,deferred:Boolean=false)=
            CheckResult(actual,after,status,deferred,error,backend.name)
        try{
            if(!valid())return result(null,null,"Lịch đã dừng hoặc thay đổi",true)
            val capability=backend.health()
            if(!capability.canRead)return result(null,null,capability.message,true,capability.retryable)
            val actual=when(val read=backend.read()){
                is ReadResult.Value->read.enabled
                is ReadResult.Failure->return result(null,null,read.message,true,read.retryable)
            }
            if(actual==desired)return result(actual,actual,"Đúng giá trị yêu cầu")
            if(!apply)return result(actual,actual,"Phát hiện sai khác – chỉ giám sát")
            if(!capability.canWrite || !backend.health().canWrite)return result(actual,actual,"Phát hiện sai khác; không có quyền chỉnh đã xác minh",true)
            if(!valid())return result(actual,actual,"Lịch đã dừng hoặc thay đổi; không ghi",true)
            when(val write=backend.write(desired)){
                is WriteResult.Failure->return result(actual,null,write.message,true,write.retryable)
                WriteResult.Accepted->{}
            }
            // Verify after the write even if the schedule changes in the meantime.
            return when(val check=backend.read()){
                is ReadResult.Value->if(check.enabled==desired)result(actual,check.enabled,"Đã chỉnh và xác minh") else result(actual,check.enabled,"Đọc lại không khớp; không ghi lại",true)
                is ReadResult.Failure->result(actual,null,"Đã gửi lệnh nhưng chưa xác minh: "+check.message,true,check.retryable)
            }
        }catch(_:SecurityException){return result(null,null,"Không có quyền truy cập backend",true)}
        catch(_:Exception){return result(null,null,"Backend gặp lỗi; không ghi tiếp",true,true)}
    }
}
