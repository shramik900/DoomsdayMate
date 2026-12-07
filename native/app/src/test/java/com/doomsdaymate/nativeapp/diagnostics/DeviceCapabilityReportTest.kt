package com.doomsdaymate.nativeapp.diagnostics
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class DeviceCapabilityReportTest {
 private fun report(root:Boolean=true,kvm:Boolean=true,kvmAccess:Boolean=true,binder:Boolean=true,namespaces:Boolean=true,cgroups:Boolean=true)=DeviceCapabilityReport(
  "unknown",0,"Xiaomi","Redmi Note 12 Pro 5G",listOf("arm64-v8a"),12288,5000,
  root,if(root) "uid=0(root)" else "",kvm,kvmAccess,binder,namespaces,cgroups)
 @Test fun hardwareVmRequiresRootAndAccessibleKvm(){
  assertTrue(report().hardwareVmPrerequisitesPresent)
  assertFalse(report(root=false).hardwareVmPrerequisitesPresent)
  assertFalse(report(kvm=false).hardwareVmPrerequisitesPresent)
  assertFalse(report(kvmAccess=false).hardwareVmPrerequisitesPresent)
 }
 @Test fun containersRequireBinderNamespacesAndCgroups(){
  assertTrue(report().containerPrerequisitesPresent)
  assertFalse(report(root=false).containerPrerequisitesPresent)
  assertFalse(report(binder=false).containerPrerequisitesPresent)
  assertFalse(report(namespaces=false).containerPrerequisitesPresent)
  assertFalse(report(cgroups=false).containerPrerequisitesPresent)
 }
}