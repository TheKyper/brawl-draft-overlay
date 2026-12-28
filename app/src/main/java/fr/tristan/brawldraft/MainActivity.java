package fr.tristan.brawldraft;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.graphics.Color;
import android.widget.*;

public class MainActivity extends Activity {
    TextView a11yStatus;
    protected void onResume(){
        super.onResume();
        if(a11yStatus==null)return;
        // V50 : mémoriser que l'accessibilité était activée, pour
        // signaler clairement si HyperOS l'a coupée après une maj.
        android.content.SharedPreferences prefs=
            getSharedPreferences("state",MODE_PRIVATE);
        if(A11yService.enabledInSettings(this)){
            prefs.edit().putBoolean("a11yWasOn",true).apply();
            a11yStatus.setText("● Accessibility on.");
        }else if(prefs.getBoolean("a11yWasOn",false)){
            a11yStatus.setText("○ Accessibility was turned off by the system. "
                +"Allow restricted settings, then turn it back on below.");
        }else a11yStatus.setText("○ Accessibility off.");
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(BsStyle.dp(this,16),BsStyle.dp(this,20),
            BsStyle.dp(this,16),BsStyle.dp(this,24));
        root.setBackground(BsStyle.grad(this,0xFF0D2450,BsStyle.DARK,0,0,0));
        // v12 : pas de bloc d'instructions en haut (retour Tristan).
        // v33 : en-tête sobre, étoile jaune en touche légère.
        LinearLayout head=new LinearLayout(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(BsStyle.dp(this,2),BsStyle.dp(this,4),
            BsStyle.dp(this,2),BsStyle.dp(this,14));
        TextView star=new TextView(this);
        star.setText("\u2605");star.setGravity(android.view.Gravity.CENTER);
        BsStyle.title(this,star,22,BsStyle.INK);
        star.setBackground(BsStyle.chunky(this,BsStyle.YELLOW,12,0,0));
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(
            BsStyle.dp(this,46),BsStyle.dp(this,46));
        sl.setMargins(0,0,BsStyle.dp(this,13),0);star.setLayoutParams(sl);
        head.addView(star);
        LinearLayout titles=new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView t=new TextView(this);
        t.setText("BRAWL DRAFT");t.setLetterSpacing(.04f);
        BsStyle.title(this,t,27,Color.WHITE); titles.addView(t);
        TextView sub=new TextView(this);
        sub.setText("Ranked overlay");sub.setLetterSpacing(.06f);
        BsStyle.body(this,sub,13,BsStyle.MUTED); titles.addView(sub);
        head.addView(titles);
        root.addView(head);
        LinearLayout secOverlay=BsStyle.card(this,root,"Overlay");
        Button perm=BsStyle.button(this,"1. Allow display over other apps",
            BsStyle.BLUE,0xFF003399,15);
        perm.setOnClickListener(v->startActivity(new Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        secOverlay.addView(perm);
        Button start=BsStyle.button(this,"2. Start overlay",
            BsStyle.GREEN,0xFF1B7A12,17);
        start.setOnClickListener(v->{
            if(!Settings.canDrawOverlays(this)){
                Toast.makeText(this,"Allow display over other apps first",Toast.LENGTH_LONG).show();return;}
            Intent i=new Intent(this,OverlayService.class);
            if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
            Toast.makeText(this,"Bubble started, open Brawl Stars",Toast.LENGTH_LONG).show();
        });
        secOverlay.addView(start);
        Button stop=BsStyle.ghostButton(this,"Stop overlay",BsStyle.RED,15);
        stop.setOnClickListener(v->stopService(new Intent(this,OverlayService.class)));
        secOverlay.addView(stop);
        // Mise à jour de l'appli : ici dans MainActivity, pas dans l'overlay (v6)
        LinearLayout secUpd=BsStyle.card(this,root,"Update",BsStyle.CYAN);
        TextView ver=BsStyle.text(this,
            "Current version: v"+Updater.appVersionName(this),15);
        secUpd.addView(ver);
        TextView updStatus=BsStyle.text(this,"Checking for updates…",14);
        secUpd.addView(updStatus);
        ProgressBar updBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        updBar.setMax(100);updBar.setProgress(0);
        updBar.setVisibility(android.view.View.GONE);
        secUpd.addView(updBar);
        Button updBtn=BsStyle.button(this,"⬇ Update",
            BsStyle.GREEN,0xFF1B7A12,18);
        updBtn.setVisibility(android.view.View.GONE);
        updBtn.setOnClickListener(v->{
            if(!Updater.updateAvailable()){
                updStatus.setText("Checking for updates…");
                Updater.check(this,true,msg2->{
                    if(Updater.updateAvailable()){
                        updStatus.setText("New version v"+Updater.latestVersionName+" available.");
                        updBtn.setText("⬇ Update (v"+Updater.latestVersionName+")");
                    }else if(Updater.manifestChecked){
                        updStatus.setText("Up to date (latest v"+Updater.latestVersionName+").");
                        updBtn.setVisibility(android.view.View.GONE);
                    }else updStatus.setText(Updater.updateStatus);
                });
                return;
            }
            updBtn.setEnabled(false);
            updBar.setVisibility(android.view.View.VISIBLE);
            updBar.setProgress(0);
            updStatus.setText("Downloading update…");
            Updater.downloadAndInstall(this,msg->{
                updStatus.setText(msg);
                updBtn.setEnabled(true);
                if(msg.startsWith("APK")){
                    updBar.setProgress(100);
                }else{
                    // Échec : les morceaux déjà là sont gardés, reprise au tap.
                    updBtn.setText("↻ Retry update (v"+Updater.latestVersionName+")");
                    updBtn.setVisibility(android.view.View.VISIBLE);
                }
            },(pct,step)->{
                updBar.setProgress(pct);
                updStatus.setText(step);
            });
        });
        secUpd.addView(updBtn);
        // Secours (v25, retour Tristan) : un tap télécharge directement
        // la dernière version publiée et propose l'installation, comme
        // les liens directs du chat. Pas de page GitHub à fouiller.
        Button secours=BsStyle.button(this,
            "⬇ Backup: download the latest version directly",
            BsStyle.BLUE,0xFF003399,14);
        secours.setOnClickListener(v->{
            secours.setEnabled(false);
            updBar.setVisibility(android.view.View.VISIBLE);
            updBar.setProgress(0);
            updStatus.setText("Looking for the latest version…");
            final boolean[] started={false};
            Updater.check(this,true,msg->{
                if(started[0])return;
                if(!Updater.manifestReady()){
                    if(!Updater.manifestChecked){
                        updStatus.setText("Latest version not found: "
                            +"GitHub unreachable, try again in a moment.");
                        secours.setEnabled(true);
                    }
                    return;
                }
                started[0]=true;
                updStatus.setText("Downloading v"
                    +Updater.latestVersionName+" directly…");
                Updater.downloadAndInstall(this,msg2->{
                    updStatus.setText(msg2);
                    secours.setEnabled(true);
                    if(msg2.startsWith("APK"))updBar.setProgress(100);
                },(pct,step)->{
                    updBar.setProgress(pct);
                    updStatus.setText(step);
                });
            });
        });
        secUpd.addView(secours);
        // Pack portraits (v12) : téléchargement séparé, hors APK de base
        LinearLayout secExtra=BsStyle.card(this,root,"Portraits and accessibility",BsStyle.CYAN);
        Button portraits=BsStyle.button(this,Portraits.installed(this)
            ?"Portraits installed (download again)"
            :"Download portraits (for reading picks/bans)",
            0xFF1D3A7A,0xFF12275E,14);
        portraits.setOnClickListener(v->{
            portraits.setEnabled(false);
            portraits.setText("Downloading portraits…");
            new Thread(()->{
                String msg=Portraits.download(this);
                runOnUiThread(()->{portraits.setEnabled(true);portraits.setText(msg);});
            }).start();
        });
        secExtra.addView(portraits);
        // V16 : accessibilité optionnelle. v19 : instructions retirées
        // (retour Tristan), il ne reste que l'état et le bouton.
        a11yStatus=BsStyle.text(this,"",14); secExtra.addView(a11yStatus);
        Button a11yBtn=BsStyle.button(this,"Open Accessibility settings",
            0xFF1D3A7A,0xFF12275E,14);
        a11yBtn.setOnClickListener(v->{
            try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
            catch(Exception e){Toast.makeText(this,
                "Open Settings > Additional settings > Accessibility",
                Toast.LENGTH_LONG).show();}
        });
        secExtra.addView(a11yBtn);
        // V50 : accès direct à la fiche de l'appli, où vivent
        // « Allow restricted settings » (menu ⋮), Autostart et
        // Battery saver > No restrictions sur HyperOS. Ce sont les
        // trois réglages qui empêchent le système de couper le
        // service après une maj ou un nettoyage mémoire.
        Button appInfoBtn=BsStyle.button(this,
            "App info: restricted settings, autostart, battery",
            0xFF1D3A7A,0xFF12275E,14);
        appInfoBtn.setOnClickListener(v->{
            try{startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:"+getPackageName())));}
            catch(Exception e){Toast.makeText(this,
                "Open Settings > Apps > Brawl Draft Overlay",
                Toast.LENGTH_LONG).show();}
        });
        secExtra.addView(appInfoBtn);
        Updater.loadCache(this);
        PoolUi poolUi=new PoolUi(this);
        poolUi.addTo(root);
        Updater.check(this,true,msg->{
            poolUi.refresh();
            if(Updater.updateAvailable()){
                updStatus.setText("New version v"+Updater.latestVersionName+" available.");
                updBtn.setText("⬇ Update (v"+Updater.latestVersionName+")");
                updBtn.setVisibility(android.view.View.VISIBLE);
            }else if(Updater.manifestChecked){
                updStatus.setText("Up to date (latest v"+Updater.latestVersionName+"). "+Updater.dataStatus);
                updBtn.setVisibility(android.view.View.GONE);
            }else{
                updStatus.setText(Updater.updateStatus+". "+Updater.dataStatus);
                updBtn.setText("↻ Check for updates again");
                updBtn.setVisibility(android.view.View.VISIBLE);
            }
        });
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(BsStyle.DARK);
        scroll.addView(root);
        setContentView(scroll);
    }
}
