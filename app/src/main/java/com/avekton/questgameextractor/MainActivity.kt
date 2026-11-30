package com.avekton.questgameextractor
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.app.AlertDialog
import android.os.Bundle
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
class MainActivity : Activity() {
 private lateinit var list: LinearLayout
 private lateinit var status: TextView
 private val bg=Color.rgb(9,12,31); private val panel=Color.rgb(24,30,62); private val cyan=Color.rgb(77,225,255)
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState);window.statusBarColor=bg;window.navigationBarColor=bg
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,18,24,12);setBackgroundColor(bg)}
  root.addView(TextView(this).apply{text="✦ QUEST GAME EXTRACTOR";textSize=25f;setTextColor(cyan);gravity=Gravity.CENTER_VERTICAL},LinearLayout.LayoutParams(-1,56))
  root.addView(TextView(this).apply{text="Installed app browser • APK export • File type inspector";textSize=14f;setTextColor(Color.LTGRAY)})
  val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  actions.addView(button("SCAN INSTALLED GAMES"){scanApps()},LinearLayout.LayoutParams(0,54,1f))
  actions.addView(button("INSPECT FILE"){showInspector()},LinearLayout.LayoutParams(0,54,1f).apply{leftMargin=12})
  root.addView(actions,LinearLayout.LayoutParams(-1,64))
  status=TextView(this).apply{setTextColor(Color.WHITE);textSize=14f;text="Scanning…";setPadding(4,8,4,8)};root.addView(status)
  val scroll=ScrollView(this);list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};scroll.addView(list);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  root.addView(TextView(this).apply{text="LIMITS: Android only exposes files this app is allowed to access. Private game data, protected assets, account data and Android/data folders are not bypassed. APKs may not reinstall because of store licensing, signatures or split dependencies.";textSize=11f;setTextColor(Color.LTGRAY);setPadding(4,10,4,2)})
  setContentView(root);scanApps()
 }
 private fun button(label:String,action:()->Unit)=Button(this).apply{text=label;textSize=12f;setTextColor(Color.WHITE);setBackgroundColor(Color.rgb(38,75,118));setOnClickListener{action()}}
 private fun scanApps(){
  list.removeAllViews()
  try{
   @Suppress("DEPRECATION") val apps=packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
   val filtered=apps.filter{it.packageName!=packageName&&(it.flags and ApplicationInfo.FLAG_SYSTEM)==0}.sortedBy{packageManager.getApplicationLabel(it).toString().lowercase()}
   filtered.forEach{info->
    val name=packageManager.getApplicationLabel(info).toString()
    val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(12,8,12,8);setBackgroundColor(panel)}
    row.addView(TextView(this).apply{text=name+"\n"+info.packageName;textSize=14f;setTextColor(Color.WHITE)},LinearLayout.LayoutParams(0,60,1f))
    row.addView(button("EXPORT APK"){exportApk(info)},LinearLayout.LayoutParams(130,48))
    list.addView(row,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})
   }
   status.text="Found "+filtered.size+" user-installed apps. Select EXPORT APK."
  }catch(e:Exception){status.text="Scan failed: "+e.localizedMessage}
 }
 private fun exportApk(info:ApplicationInfo){
  try{
   val outDir=File(getExternalFilesDir(null),"Extracted/"+info.packageName).apply{mkdirs()}
   val paths=buildList{add(info.sourceDir);info.splitSourceDirs?.forEach{add(it)}}
   var copied=0
   paths.forEachIndexed{index,path->val source=File(path);if(source.exists()&&source.isFile){val target=File(outDir,if(index==0)"base.apk" else "split_"+index+".apk");FileInputStream(source).use{input->FileOutputStream(target).use{output->input.copyTo(output)}};copied++}}
   status.text=if(copied>0)"Exported "+copied+" APK file(s) to "+outDir.absolutePath else "Android did not expose readable APK files for "+info.packageName
  }catch(e:Exception){status.text="Export blocked or failed: "+e.localizedMessage}
 }
 private fun showInspector(){
  val types=listOf(".apk" to "Android app package containing code/resources. Archive inspection is possible; edits or re-signing can break signatures.",".obb" to "Legacy expansion data. Access depends on Android permissions; not decrypted here.",".so" to "Native compiled library; generally not human-editable.",".dll" to "Windows/.NET library, not normally a Quest runtime library.",".json / .xml" to "Structured text/configuration; viewable/editable if accessible, but edits may break the app.",".png / .jpg / .webp" to "Image or texture; previewable. Replacements may require the original asset pipeline.",".wav / .ogg / .mp3" to "Audio formats; game-specific encoding may apply.",".fbx / .obj / .glb" to "3D model interchange formats; use compatible 3D software.",".bundle / .assets / .ress" to "Unity asset containers; specialized tools and matching versions may be needed.",".pak" to "Common Unreal Engine content archive; may be encrypted or version-specific.",".dat / .bin" to "Generic binary data; purpose depends on the app.")
  val scroll=ScrollView(this);scroll.addView(TextView(this).apply{text=types.joinToString("\n\n"){it.first+"\n"+it.second};textSize=14f;setTextColor(Color.WHITE);setPadding(24,24,24,24)})
  AlertDialog.Builder(this).setTitle("FILE TYPE INSPECTOR").setView(scroll).setNeutralButton("CHOOSE A FILE"){_,_->
   val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*"}
   startActivityForResult(intent,501)
  }.setPositiveButton("CLOSE",null).show()
 }
 @Deprecated("Deprecated in Android")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode==501&&resultCode==Activity.RESULT_OK){
   val uri=data?.data ?: return
   val name=uri.lastPathSegment?.substringAfterLast('/') ?: "Selected file"
   val ext=name.substringAfterLast('.', "").lowercase()
   val bytes=try{contentResolver.openAssetFileDescriptor(uri,"r")?.use{it.length} ?: -1L}catch(_:Exception){-1L}
   val explanation=when(ext){
    "apk"->"Android application package. Contains compiled code and resources; not the original editable source."
    "obb"->"Legacy Android expansion-data container; access and content depend on the game."
    "so"->"Compiled native shared library; not normally editable as text."
    "json","xml","txt","ini","cfg"->"Structured text or configuration. It may be editable if it is not encoded or protected."
    "png","jpg","jpeg","webp"->"Image or texture file. This inspector identifies it but does not decode every image format."
    "wav","ogg","mp3"->"Audio file; use a compatible media player to listen."
    "fbx","obj","glb","gltf"->"3D model or scene interchange file; requires a compatible 3D viewer/editor."
    "bundle","assets","ress"->"Often a Unity asset container; specialized version-aware tools are required."
    "pak"->"Often an Unreal Engine content archive; it may be encrypted or version-specific."
    "dat","bin"->"Generic binary data; extension alone cannot identify its purpose."
    else->"Unknown or application-specific file type. Extension alone is not enough to identify its contents."
   }
   AlertDialog.Builder(this).setTitle(name).setMessage("Extension: ."+(ext.ifEmpty{"(none)"})+"\\nSize: "+(if(bytes>=0) "$bytes bytes" else "unknown")+"\\n\\n"+explanation).setPositiveButton("OK",null).show()
  }
 }
}