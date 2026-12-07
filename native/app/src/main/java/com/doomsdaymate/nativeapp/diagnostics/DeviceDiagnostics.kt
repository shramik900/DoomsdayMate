package com.doomsdaymate.nativeapp.diagnostics
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class DeviceCapabilityReport(
 val androidVersion:String,val sdkInt:Int,val manufacturer:String,val model:String,
 val supportedAbis:List<String>,val totalRamMb:Long,val availableRamMb:Long,
 val rootGranted:Boolean,val rootIdentity:String,val kvmDevicePresent:Boolean,
 val kvmAccessibleAsRoot:Boolean,val binderPresent:Boolean,val namespacesPresent:Boolean,
 val cgroupsV2Present:Boolean
) {
 val containerPrerequisitesPresent:Boolean get()=rootGranted && binderPresent && namespacesPresent && cgroupsV2Present
 val hardwareVmPrerequisitesPresent:Boolean get()=rootGranted && kvmDevicePresent && kvmAccessibleAsRoot
 fun summary():String=listOf(
  "Android "+androidVersion+" (API "+sdkInt+")",manufacturer+" "+model,
  "RAM: "+totalRamMb+" МБ всего, "+availableRamMb+" МБ доступно",
  "ABI: "+supportedAbis.joinToString(),
  if(rootGranted) "Root: доступ подтверждён ("+rootIdentity+")" else "Root: доступ не подтверждён",
  if(kvmDevicePresent) "/dev/kvm: найден" else "/dev/kvm: отсутствует",
  if(kvmAccessibleAsRoot) "KVM: доступен root" else "KVM: недоступен",
  if(binderPresent) "Binder: найден" else "Binder: не найден",
  if(namespacesPresent) "Linux namespaces: найдены" else "Linux namespaces: не найдены",
  if(cgroupsV2Present) "cgroups v2: найдены" else "cgroups v2: не найдены"
 ).joinToString("\n")
}
object DeviceCapabilityProbe {
 suspend fun inspect(context:Context):DeviceCapabilityReport=withContext(Dispatchers.IO) {
  val memory=ActivityManager.MemoryInfo()
  (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
  val root=runRootReadOnly("id")
  val rootGranted=root.first && root.second.contains("uid=0")
  val kvm=if(rootGranted) runRootReadOnly("test -c /dev/kvm && test -r /dev/kvm && echo KVM_OK") else false to ""
  DeviceCapabilityReport(
   Build.VERSION.RELEASE ?: "неизвестно",Build.VERSION.SDK_INT,Build.MANUFACTURER.orEmpty(),
   Build.MODEL.orEmpty(),Build.SUPPORTED_ABIS.toList(),
   memory.totalMem/(1024L*1024L),memory.availMem/(1024L*1024L),
   rootGranted,root.second.trim().take(120),File("/dev/kvm").exists()||kvm.second.contains("KVM_OK"),
   kvm.first&&kvm.second.contains("KVM_OK"),
   listOf("/dev/binder","/dev/vndbinder").any{File(it).exists()},
   File("/proc/self/ns/pid").exists()&&File("/proc/self/ns/mnt").exists(),
   File("/sys/fs/cgroup/cgroup.controllers").exists()
  )
 }
 private fun runRootReadOnly(command:String):Pair<Boolean,String> = try {
  val process=ProcessBuilder("su","-c",command).redirectErrorStream(true).start()
  if(!process.waitFor(3,TimeUnit.SECONDS)){process.destroyForcibly();false to "timeout"}
  else {val output=process.inputStream.bufferedReader().use{it.readText().take(512)};(process.exitValue()==0) to output}
 } catch(error:Exception){false to (error.message?:error.javaClass.simpleName)}
}

@Composable
fun DeviceDiagnosticsScreen(report:DeviceCapabilityReport?,running:Boolean,onInspect:()->Unit) {
 Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  Text("Диагностика устройства",style=MaterialTheme.typography.headlineSmall)
  Text("Проверяем компоненты Android для локальной изоляции. Root проверяется только после нажатия кнопки.")
  Button(onClick=onInspect,enabled=!running,modifier=Modifier.fillMaxWidth()) {
   if(running) CircularProgressIndicator() else Text("Проверить Redmi")
  }
  if(report!=null) {
   Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Text(report.manufacturer+" "+report.model,style=MaterialTheme.typography.titleLarge)
     Text("Android "+report.androidVersion+" · API "+report.sdkInt)
     Text("ОЗУ: "+report.totalRamMb+" МБ · доступно: "+report.availableRamMb+" МБ")
     Text("ABI: "+report.supportedAbis.joinToString())
     Text("Root: "+(if(report.rootGranted) "подтверждён" else "не подтверждён"))
     Text("KVM: "+(if(report.hardwareVmPrerequisitesPresent) "доступен" else "не подтверждён"))
     Text("Контейнерные компоненты: "+(if(report.containerPrerequisitesPresent) "обнаружены" else "неполный набор"))
     Spacer(Modifier.height(4.dp))
     Text(report.summary(),style=MaterialTheme.typography.bodySmall)
    }
   }
   Text(if(report.hardwareVmPrerequisitesPresent)
    "KVM найден. Это предварительная проверка, а не гарантия запуска 20 игровых экземпляров."
    else "Аппаратная Android-виртуализация пока не подтверждена. Контейнеры требуют отдельной проверки ядра и графики.",
    color=MaterialTheme.colorScheme.secondary,style=MaterialTheme.typography.bodySmall)
   Text("Проверка только читает системные сведения и не меняет настройки устройства.",style=MaterialTheme.typography.bodySmall)
  } else Text("Результаты ещё не получены.")
 }
}