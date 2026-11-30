package com.avekton.questgameextractor
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import androidx.core.content.FileProvider

class MainActivity : Activity() {
 private val bg=Color.rgb(9,12,28); private val card=Color.rgb(24,31,57); private val accent=Color.rgb(92,220,255); private val muted=Color.rgb(170,185,210)
 private lateinit var status:TextView; private lateinit var filesBox:LinearLayout; private lateinit var gamesBox:LinearLayout; private lateinit var gamesStatus:TextView
 private val files=mutableListOf<Pair<String,Uri>>()
 private var pendingExport:android.content.pm.ApplicationInfo?=null
 private var exportSources:List<Pair<String,String>> = emptyList()
 private var exportIndex=0
 private var exportCount=0
 private var rootEnabled=false
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=bg;window.navigationBarColor=bg;home();checkForUpdates(false)}
 override fun onResume(){super.onResume();if(::gamesBox.isInitialized)refreshInstalledGames()}
 private fun home(){
  val root=LinearLayout(this).apply{orientation=1;setPadding(20,18,20,14);setBackgroundColor(bg)}
  val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=1}
  val brand=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(0,0,0,8)}
  brand.addView(ImageView(this).apply{setImageResource(com.avekton.questgameextractor.R.drawable.qge_logo);scaleType=ImageView.ScaleType.FIT_CENTER},LinearLayout.LayoutParams(58,58))
  brand.addView(LinearLayout(this).apply{orientation=1;addView(TextView(this@MainActivity).apply{text="QUEST GAME EXTRACTOR";textSize=20f;typeface=Typeface.DEFAULT_BOLD;setTextColor(accent)});addView(TextView(this@MainActivity).apply{text="GAME LIBRARY  •  FILE INTELLIGENCE";textSize=10f;setTextColor(muted)})})
  body.addView(brand)
  body.addView(label("Your installed games, automatically detected.",16f,Color.WHITE))
  body.addView(section("INSTALLED GAMES"))
  gamesStatus=label("Detecting installed games…",13f,accent);body.addView(gamesStatus)
  gamesBox=LinearLayout(this).apply{orientation=1};body.addView(gamesBox)
  body.addView(action("↻  REFRESH GAME LIBRARY","Scan installed apps again"){refreshInstalledGames()})
  body.addView(section("ROOT ACCESS"))
  body.addView(action("⚿  ENABLE ROOT ACCESS","Request superuser permission on rooted headsets"){requestRootAccess()})
  body.addView(action("⬆  CHECK FOR APP UPDATES","Check for and install the latest app version"){checkForUpdates(true)})
  body.addView(label("Browse • export installed game APKs • inspect game files",12f,muted))
  body.addView(section("QUICK ACTIONS"))
  body.addView(action("＋  CHOOSE GAME FOLDER","Scan a folder you select"){chooseFolder()})
  body.addView(action("▣  OPEN APK FILE","Launch Android's installer for a selected APK"){chooseApk()})
  body.addView(action("⌕  INSPECT A FILE","Identify its type, purpose and editability"){chooseFile()})
  body.addView(section("OFFLINE MOD WORKSHOP"))
  body.addView(label("Understand save/config files and game assets. Use game-supported mods and back up saves before editing.",13f,muted))
  body.addView(action("✦  MODDING GUIDE","What can be changed safely"){modGuide()})
  body.addView(section("FOLDER CONTENTS"))
  status=label("Choose a folder to start scanning.",13f,accent);body.addView(status)
  filesBox=LinearLayout(this).apply{orientation=1};body.addView(filesBox)
  body.addView(label("Android only allows access to folders you grant. Private game sandboxes, encryption, DRM and anti-cheat are not bypassed.",11f,muted))
  scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
 }

 private fun refreshInstalledGames(){
  gamesBox.removeAllViews()
  try{
   val all=packageManager.getInstalledApplications(android.content.pm.PackageManager.MATCH_ALL).filter{it.packageName!=packageName}
   val categorized=all.filter{android.os.Build.VERSION.SDK_INT>=26 && it.category==android.content.pm.ApplicationInfo.CATEGORY_GAME}
   // Quest titles are not consistently tagged CATEGORY_GAME; include all packages with a launcher activity, including preloaded titles.
   val launchable=all.filter{packageManager.getLaunchIntentForPackage(it.packageName)!=null}
   val combined=(categorized+launchable).distinctBy{it.packageName}
   val games=combined.sortedWith(compareByDescending<android.content.pm.ApplicationInfo>{it in categorized}.thenBy{packageManager.getApplicationLabel(it).toString().lowercase()})
   gamesStatus.text="${games.size} installed games and launchable apps detected (${categorized.size} tagged as games)."
   if(games.isEmpty()){gamesBox.addView(label("No installed games were visible to Android. Install a game, then refresh.",13f,muted));return}
   games.forEach{app->
    val name=packageManager.getApplicationLabel(app).toString()
    val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(9,8,7,8);setBackgroundColor(card);layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=6}}
    row.addView(ImageView(this).apply{try{setImageDrawable(packageManager.getApplicationIcon(app))}catch(_:Exception){};scaleType=ImageView.ScaleType.FIT_CENTER},LinearLayout.LayoutParams(46,46))
    row.addView(LinearLayout(this).apply{orientation=1;setPadding(10,0,4,0);addView(TextView(this@MainActivity).apply{text=name;textSize=14f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE)});addView(TextView(this@MainActivity).apply{text=app.packageName;textSize=9f;setTextColor(muted)})},LinearLayout.LayoutParams(0,-2,1f))
    row.addView(Button(this).apply{text="EXPORT APK";textSize=9f;setOnClickListener{chooseExportFolder(app)}})
    row.setOnClickListener{alert(name,"Installed package: ${app.packageName}\n\nChoose EXPORT APK to copy this installed app’s base APK and any split APK files into a folder you select.")}
    gamesBox.addView(row)
   }
  }catch(e:Exception){gamesStatus.text="Could not read installed apps: ${e.localizedMessage}"}
 }

 private fun label(s:String,z:Float,c:Int)=TextView(this).apply{text=s;textSize=z;setTextColor(c);setPadding(2,6,2,6)}
 private fun section(s:String)=TextView(this).apply{text=s;textSize=12f;typeface=Typeface.DEFAULT_BOLD;setTextColor(accent);setPadding(2,13,2,6)}
 private fun action(t:String,s:String,f:()->Unit)=LinearLayout(this).apply{orientation=1;setPadding(14,10,14,10);setBackgroundColor(card);addView(label(t,15f,Color.WHITE));addView(label(s,11f,muted));setOnClickListener{f()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=7}}
 private fun chooseFolder(){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),101)}
 private fun chooseApk(){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),102)}
 private fun chooseFile(){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),103)}
 private fun chooseExportFolder(app:android.content.pm.ApplicationInfo){
  pendingExport=app
  val name=packageManager.getApplicationLabel(app).toString().replace(Regex("[^A-Za-z0-9._-]"),"_").ifBlank{"QuestGame"}
  val paths=listOfNotNull(app.sourceDir)+ (app.splitSourceDirs?.toList()?:emptyList())
  exportSources=paths.mapIndexed{index,path->
   val suffix=if(index==0)"" else "_split_${File(path).nameWithoutExtension}"
   path to "$name$suffix.apk"
  }
  exportIndex=0;exportCount=0
  requestNextExportFile()
 }
 private fun requestNextExportFile(){
  if(exportIndex>=exportSources.size){
   val app=pendingExport
   pendingExport=null
   alert("APK EXPORT COMPLETE","Saved $exportCount APK file(s) for ${app?.let{packageManager.getApplicationLabel(it).toString()}?: "the selected app"}.

Keep all split APK files together. The base APK alone may not install.")
   return
  }
  val fileName=exportSources[exportIndex].second
  val intent=Intent(Intent.ACTION_CREATE_DOCUMENT)
   .addCategory(Intent.CATEGORY_OPENABLE)
   .setType("application/vnd.android.package-archive")
   .putExtra(Intent.EXTRA_TITLE,fileName)
   .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
  try{startActivityForResult(intent,104)}catch(e:Exception){alert("SAVE DIALOG UNAVAILABLE","Quest could not open Android's Save dialog.

${e.localizedMessage?:e.javaClass.simpleName}")}
 }
 private fun exportInstalledApk(destination:Uri){
  if(exportIndex !in exportSources.indices)return
  val (path,fileName)=exportSources[exportIndex]
  try{
   val output=contentResolver.openOutputStream(destination,"w")
    ?:throw IllegalStateException("Android did not provide a writable file for $fileName.")
   output.use{out->
    if(rootEnabled){
     val escaped=path.replace("\\","\\\\").replace("\"","\\\"")
     val process=ProcessBuilder("su","-c","cat \"$escaped\"").start()
     process.inputStream.use{it.copyTo(out)}
     val err=process.errorStream.bufferedReader().readText()
     if(process.waitFor()!=0)throw IllegalStateException("Root could not read $path: $err")
    }else{
     FileInputStream(path).use{it.copyTo(out)}
    }
   }
   exportCount++;exportIndex++
   if(exportIndex<exportSources.size){
    Toast.makeText(this,"Saved $fileName. Choose a location for the next split APK.",Toast.LENGTH_LONG).show()
    requestNextExportFile()
   }else requestNextExportFile()
  }catch(e:Exception){
   alert("APK EXPORT FAILED","Saved $exportCount of ${exportSources.size} file(s).

Could not save $fileName.
${e.localizedMessage?:e.javaClass.simpleName}

If Android reports permission denied, this headset does not allow reading this app's installed APK without root access.")
  }
 }
 @Deprecated("Deprecated")
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(c!=RESULT_OK)return;val u=d?.data?:return
  try{contentResolver.takePersistableUriPermission(u,d.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION))}catch(_:Exception){}
  when(r){101->scan(u);102->install(u);103->inspect(u);104->exportInstalledApk(u)}
 }
 private fun requestRootAccess(){
  Thread{try{val p=ProcessBuilder("su","-c","id").start();val out=p.inputStream.bufferedReader().readText();val err=p.errorStream.bufferedReader().readText();val code=p.waitFor();runOnUiThread{
   if(code==0&&out.contains("uid=0")){rootEnabled=true;alert("ROOT ACCESS GRANTED","Superuser access is enabled. APK export will use root when needed.")}else{rootEnabled=false;alert("ROOT NOT AVAILABLE","This Quest did not grant root. Root requires a rooted headset and a superuser manager.\n\n"+err)}
  }}catch(e:Exception){runOnUiThread{alert("ROOT NOT AVAILABLE",e.localizedMessage?:"su is unavailable.")}}}.start()
 }
 private fun checkForUpdates(showCurrent:Boolean){
  Thread{try{
   val conn=URL("https://api.github.com/repos/dogecanfly-jpg/Quest-Game-Extractor/releases/latest").openConnection() as HttpURLConnection;conn.connectTimeout=10000;conn.readTimeout=15000;conn.setRequestProperty("Accept","application/vnd.github+json")
   val release=JSONObject(conn.inputStream.bufferedReader().use{it.readText()});conn.disconnect()
   val latest=release.optString("tag_name").removePrefix("v").toLongOrNull()?:0L
   val current=if(android.os.Build.VERSION.SDK_INT>=28)packageManager.getPackageInfo(packageName,0).longVersionCode else @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName,0).versionCode.toLong()
   val assets=release.getJSONArray("assets");var apkUrl:String?=null;for(i in 0 until assets.length()){val a=assets.getJSONObject(i);if(a.optString("name").endsWith(".apk",true)){apkUrl=a.optString("browser_download_url");break}}
   runOnUiThread{if(latest>current&&apkUrl!=null){val link=apkUrl!!;AlertDialog.Builder(this).setTitle("Update available").setMessage("A new version is available. Download and install it now?").setNegativeButton("LATER",null).setPositiveButton("UPDATE"){_,_->downloadUpdate(link)}.show()}else if(showCurrent)Toast.makeText(this,"You are running the latest version.",Toast.LENGTH_LONG).show()}
  }catch(e:Exception){if(showCurrent)runOnUiThread{Toast.makeText(this,"Update check failed: "+e.localizedMessage,Toast.LENGTH_LONG).show()}}}.start()
 }
 private fun downloadUpdate(link:String){
  Toast.makeText(this,"Downloading update…",Toast.LENGTH_LONG).show();Thread{try{
   val conn=URL(link).openConnection() as HttpURLConnection;conn.connectTimeout=15000;conn.readTimeout=60000;val apk=File(cacheDir,"qge-update.apk");conn.inputStream.use{input->apk.outputStream().use{input.copyTo(it)}};conn.disconnect()
   runOnUiThread{try{if(android.os.Build.VERSION.SDK_INT>=26&&!packageManager.canRequestPackageInstalls()){AlertDialog.Builder(this).setTitle("Allow updates").setMessage("Allow this app to install updates, then retry.").setPositiveButton("SETTINGS"){_,_->startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:$packageName")))}.setNegativeButton("CANCEL",null).show();return@runOnUiThread};val uri=FileProvider.getUriForFile(this,packageName+".provider",apk);startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){alert("UPDATE INSTALL FAILED",e.localizedMessage?:"Could not open Android installer.")}}
  }catch(e:Exception){runOnUiThread{alert("UPDATE DOWNLOAD FAILED",e.localizedMessage?:"Download failed.")}}}.start()
 }
 private fun install(u:Uri){
  try{
   if(android.os.Build.VERSION.SDK_INT>=26&&!packageManager.canRequestPackageInstalls()){
    AlertDialog.Builder(this).setTitle("Allow APK installation").setMessage("Android needs permission to install APKs you choose. Allow this app, then select the APK again.")
     .setNegativeButton("CANCEL",null).setPositiveButton("OPEN SETTINGS"){_,_->startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:$packageName")))}.show();return
   }
   startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
  }catch(e:Exception){alert("Installer unavailable","Android could not open this APK. Some games require multiple split APKs. ${e.localizedMessage}")}
 }
 private fun scan(tree:Uri){
  filesBox.removeAllViews();files.clear();status.text="Scanning selected folder…"
  try{val id=DocumentsContract.getTreeDocumentId(tree);walk(tree,DocumentsContract.buildDocumentUriUsingTree(tree,id),0);status.text="Found ${files.size} files. Select one to inspect.";if(files.isEmpty())filesBox.addView(label("No readable files found.",13f,muted))}
  catch(e:Exception){status.text="Folder scan failed: ${e.localizedMessage}"}
 }
 private fun walk(tree:Uri,folder:Uri,depth:Int){
  if(depth>8||files.size>=600)return
  val children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(folder))
  val cols=arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE)
  contentResolver.query(children,cols,null,null,null)?.use{cur->
   val idc=cur.getColumnIndex(cols[0]);val nc=cur.getColumnIndex(cols[1]);val mc=cur.getColumnIndex(cols[2])
   while(cur.moveToNext()&&files.size<600){val id=cur.getString(idc);val name=cur.getString(nc)?:"Unnamed";val mime=cur.getString(mc)?:"";val doc=DocumentsContract.buildDocumentUriUsingTree(tree,id)
    if(mime==DocumentsContract.Document.MIME_TYPE_DIR)walk(tree,doc,depth+1) else{files.add(name to doc);row(name,doc)}
   }
  }
 }
 private fun row(name:String,u:Uri){val r=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(8,4,4,4);setBackgroundColor(card);layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=4}}
  r.addView(label(name,12f,Color.WHITE),LinearLayout.LayoutParams(0,-2,1f))
  r.addView(Button(this).apply{text=if(name.endsWith(".apk",true))"INSTALL" else "EXPLAIN";textSize=10f;setOnClickListener{if(name.endsWith(".apk",true))install(u)else inspect(u,name)}});filesBox.addView(r)
 }
 private fun inspect(u:Uri,given:String?=null){
  val name=given?:try{contentResolver.query(u,arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null} }catch(_:Exception){null}?: "Selected file"
  val ext=name.substringAfterLast('.', "").lowercase();val info=explain(ext)
  val size=try{contentResolver.openAssetFileDescriptor(u,"r")?.use{it.length}?:-1L}catch(_:Exception){-1L}
  val preview=if(ext in listOf("txt","json","xml","ini","cfg","yaml","yml","csv","log"))try{contentResolver.openInputStream(u)?.use{BufferedReader(InputStreamReader(it)).readText().take(1400)}}catch(_:Exception){null}else null
  val msg="FILE: $name\nTYPE: ${ext.uppercase().ifBlank{"Unknown"}}\nSIZE: ${if(size>=0)size.toString()+" bytes" else "Unavailable"}\n\n${info.first}\n\nEDITABILITY: ${info.second}\n\nSAFETY: ${info.third}"+(preview?.let{"\n\nTEXT PREVIEW:\n$it"}?:"")
  AlertDialog.Builder(this).setTitle("FILE INTELLIGENCE").setMessage(msg).setPositiveButton("DONE",null).setNeutralButton(if(ext=="apk")"INSTALL APK" else "OPEN FILE"){_,_->if(ext=="apk")install(u)else openFile(u,ext)}.show()
 }
 private fun explain(e:String):Triple<String,String,String> = when(e){
  "apk"->Triple("Android app installer containing compiled code and resources. Opens Android's package installer; it is not copied into this app.","Not source code. Modifying/re-signing can break signatures and updates.","Only install trusted APKs. Some apps need split APKs.")
  "obb"->Triple("Legacy expansion-data archive, often used for large game assets.","Not normally editable directly; games expect a specific layout.","May be encrypted or validated.")
  "json","xml","ini","cfg","yaml","yml"->Triple("Structured text/configuration. May contain settings, item definitions, UI layout, localization or mod settings; exact purpose depends on its folder and game.","Text-editable if the game supports external config/mods. This version previews but does not change files.","Back up first. Invalid syntax can stop a game loading.")
  "sav","save","dat"->Triple("Possible save/data file for progress, inventory or player state. Extension alone cannot confirm its purpose.","Only editable when the format is understood; may be compressed, encrypted or checksummed.","Back up before testing. Never alter online/shared accounts.")
  "so"->Triple("Compiled native library used by Android/Quest apps.","Not text-editable; architecture-specific.","Changing it can crash the app or invalidate signatures.")
  "bundle","assets","ress"->Triple("Often a Unity asset container with textures, audio, meshes or scenes.","Requires tools matched to the Unity version.","May be encrypted or version-specific; keep an untouched copy.")
  "pak","ucas","utoc"->Triple("Often Unreal Engine packaged game content.","Requires tools matched to the game's engine/version.","May be encrypted or integrity-checked.")
  "png","jpg","jpeg","webp"->Triple("Image/texture, perhaps UI, artwork or game material. Its exact role depends on location.","Can be replaced only if the game supports loose/replacement assets.","Preserve dimensions, format and transparency.")
  "wav","ogg","mp3","wem"->Triple("Audio: music, dialogue, effects or UI sounds.","May be replaceable with compatible audio tools.","Game may require a particular codec/sample rate.")
  "fbx","obj","glb","gltf"->Triple("3D model or scene file, such as a character, prop or environment.","Editable in compatible 3D software; rig/material compatibility matters.","Preserve scale, skeleton and material names.")
  "ttf","otf"->Triple("Font file used for interface or in-game text.","Replaceable only if supported by the game.","Check font license and glyph coverage.")
  "bin"->Triple("Generic binary data: save, cache, resource or other data. Extension cannot identify it.","Identify exact format before editing.","Do not overwrite unknown binary files.")
  else->Triple("Unknown or game-specific file. File path, signature and engine context help identify its role. This is an offline rule-based analyzer, not a live AI service.","Unknown until format is identified. Text-like files may be readable; binary formats need specialized tools.","Do not change/delete without a backup.")
 }
 private fun openFile(u:Uri,e:String){try{val mime=when(e){"png"->"image/png";"jpg","jpeg"->"image/jpeg";"webp"->"image/webp";"txt","log"->"text/plain";"mp3"->"audio/mpeg";"ogg"->"audio/ogg";"wav"->"audio/wav";else->"*/*"};startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(_:Exception){Toast.makeText(this,"No compatible viewer found.",Toast.LENGTH_SHORT).show()}}
 private fun modGuide(){alert("OFFLINE MOD WORKSHOP","This version can identify likely save files, configs and assets; preview readable text; and open APKs with Android's installer.\n\nA game-specific save editor or in-game menu only works when the game exposes a documented save format, official mod support or a mod loader. This app does not inject into running games, change online currency, bypass DRM or evade anti-cheat.")}
 private fun alert(t:String,m:String){AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK",null).show()}
}