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
        if(a11yStatus!=null)a11yStatus.setText(A11yService.enabledInSettings(this)
            ?"● Accessibilité activée."
            :"○ Accessibilité non activée.");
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
        sub.setText("Overlay ranked");sub.setLetterSpacing(.06f);
        BsStyle.body(this,sub,13,BsStyle.MUTED); titles.addView(sub);
        head.addView(titles);
        root.addView(head);
        LinearLayout secOverlay=BsStyle.card(this,root,"Overlay");
        Button perm=BsStyle.button(this,"1. Autoriser l'affichage par-dessus",
            BsStyle.BLUE,0xFF003399,15);
        perm.setOnClickListener(v->startActivity(new Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        secOverlay.addView(perm);
        Button start=BsStyle.button(this,"2. Démarrer l'overlay",
            BsStyle.GREEN,0xFF1B7A12,17);
        start.setOnClickListener(v->{
            if(!Settings.canDrawOverlays(this)){
                Toast.makeText(this,"Autorise d'abord l'affichage par-dessus",Toast.LENGTH_LONG).show();return;}
            Intent i=new Intent(this,OverlayService.class);
            if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
            Toast.makeText(this,"Bulle lancée, ouvre Brawl Stars",Toast.LENGTH_LONG).show();
        });
        secOverlay.addView(start);
        Button stop=BsStyle.ghostButton(this,"Arrêter l'overlay",BsStyle.RED,15);
        stop.setOnClickListener(v->stopService(new Intent(this,OverlayService.class)));
        secOverlay.addView(stop);
        // Mise à jour de l'appli : ici dans MainActivity, pas dans l'overlay (v6)
        LinearLayout secUpd=BsStyle.card(this,root,"Mise à jour",BsStyle.CYAN);
        TextView ver=BsStyle.text(this,
            "Version actuelle : v"+Updater.appVersionName(this),15);
        secUpd.addView(ver);
        TextView updStatus=BsStyle.text(this,"Vérification des mises à jour…",14);
        secUpd.addView(updStatus);
        ProgressBar updBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        updBar.setMax(100);updBar.setProgress(0);
        updBar.setVisibility(android.view.View.GONE);
        secUpd.addView(updBar);
        Button updBtn=BsStyle.button(this,"⬇ Mettre à jour",
            BsStyle.GREEN,0xFF1B7A12,18);
        updBtn.setVisibility(android.view.View.GONE);
        updBtn.setOnClickListener(v->{
            if(!Updater.updateAvailable()){
                updStatus.setText("Vérification des mises à jour…");
                Updater.check(this,true,msg2->{
                    if(Updater.updateAvailable()){
                        updStatus.setText("Nouvelle version v"+Updater.latestVersionName+" disponible.");
                        updBtn.setText("⬇ Mettre à jour (v"+Updater.latestVersionName+")");
                    }else if(Updater.manifestChecked){
                        updStatus.setText("À jour (distante v"+Updater.latestVersionName+").");
                        updBtn.setVisibility(android.view.View.GONE);
                    }else updStatus.setText(Updater.updateStatus);
                });
                return;
            }
            updBtn.setEnabled(false);
            updBar.setVisibility(android.view.View.VISIBLE);
            updBar.setProgress(0);
            updStatus.setText("Téléchargement de la mise à jour…");
            Updater.downloadAndInstall(this,msg->{
                updStatus.setText(msg);
                updBtn.setEnabled(true);
                if(msg.startsWith("APK")){
                    updBar.setProgress(100);
                }else{
                    // Échec : les morceaux déjà là sont gardés, reprise au tap.
                    updBtn.setText("↻ Réessayer la mise à jour (v"+Updater.latestVersionName+")");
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
            "⬇ Secours : télécharger directement la dernière version",
            BsStyle.BLUE,0xFF003399,14);
        secours.setOnClickListener(v->{
            secours.setEnabled(false);
            updBar.setVisibility(android.view.View.VISIBLE);
            updBar.setProgress(0);
            updStatus.setText("Recherche de la dernière version…");
            final boolean[] started={false};
            Updater.check(this,true,msg->{
                if(started[0])return;
                if(!Updater.manifestReady()){
                    if(!Updater.manifestChecked){
                        updStatus.setText("Dernière version introuvable : "
                            +"GitHub injoignable, réessaie dans un instant.");
                        secours.setEnabled(true);
                    }
                    return;
                }
                started[0]=true;
                updStatus.setText("Téléchargement direct de la v"
                    +Updater.latestVersionName+"…");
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
        LinearLayout secExtra=BsStyle.card(this,root,"Portraits et accessibilité",BsStyle.CYAN);
        Button portraits=BsStyle.button(this,Portraits.installed(this)
            ?"Portraits installés (retélécharger)"
            :"Télécharger les portraits (lecture des picks/bans)",
            0xFF1D3A7A,0xFF12275E,14);
        portraits.setOnClickListener(v->{
            portraits.setEnabled(false);
            portraits.setText("Téléchargement des portraits…");
            new Thread(()->{
                String msg=Portraits.download(this);
                runOnUiThread(()->{portraits.setEnabled(true);portraits.setText(msg);});
            }).start();
        });
        secExtra.addView(portraits);
        // V16 : accessibilité optionnelle. v19 : instructions retirées
        // (retour Tristan), il ne reste que l'état et le bouton.
        a11yStatus=BsStyle.text(this,"",14); secExtra.addView(a11yStatus);
        Button a11yBtn=BsStyle.button(this,"Ouvrir les réglages Accessibilité",
            0xFF1D3A7A,0xFF12275E,14);
        a11yBtn.setOnClickListener(v->{
            try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
            catch(Exception e){Toast.makeText(this,
                "Ouvre Paramètres > Paramètres supplémentaires > Accessibilité",
                Toast.LENGTH_LONG).show();}
        });
        secExtra.addView(a11yBtn);
        Updater.loadCache(this);
        PoolUi poolUi=new PoolUi(this);
        poolUi.addTo(root);
        Updater.check(this,true,msg->{
            poolUi.refresh();
            if(Updater.updateAvailable()){
                updStatus.setText("Nouvelle version v"+Updater.latestVersionName+" disponible.");
                updBtn.setText("⬇ Mettre à jour (v"+Updater.latestVersionName+")");
                updBtn.setVisibility(android.view.View.VISIBLE);
            }else if(Updater.manifestChecked){
                updStatus.setText("À jour (distante v"+Updater.latestVersionName+"). "+Updater.dataStatus);
                updBtn.setVisibility(android.view.View.GONE);
            }else{
                updStatus.setText(Updater.updateStatus+". "+Updater.dataStatus);
                updBtn.setText("↻ Revérifier les mises à jour");
                updBtn.setVisibility(android.view.View.VISIBLE);
            }
        });
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(BsStyle.DARK);
        scroll.addView(root);
        setContentView(scroll);
    }
}
