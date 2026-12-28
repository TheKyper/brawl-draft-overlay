package fr.tristan.brawldraft;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/**
 * V50 : résultat de l'installation par session PackageInstaller.
 * Android envoie STATUS_PENDING_USER_ACTION avec l'intent de
 * confirmation à lancer ; les autres statuts sont juste signalés.
 * Installation par session (et non ACTION_VIEW sur le fichier APK) :
 * la voie « fichier téléchargé » classe l'appli comme sideloadée non
 * fiable à chaque mise à jour, ce qui réinitialisait les paramètres
 * restreints et coupait le service d'accessibilité sur le Redmi de
 * Tristan (signalé le 28 déc. 2026). La session est la voie des
 * installeurs reconnus : provenance stable, réglages conservés.
 */
public class InstallReceiver extends BroadcastReceiver {
    public void onReceive(Context ctx,Intent intent){
        int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,-1);
        if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
            Intent confirm=(Intent)intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if(confirm!=null){
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try{ctx.startActivity(confirm);return;}
                catch(Exception ignored){}
            }
            Toast.makeText(ctx,"Open Brawl Draft Overlay and tap Update again",
                Toast.LENGTH_LONG).show();
        }else if(status==PackageInstaller.STATUS_SUCCESS){
            // V62 : si l'accessibilité était activée avant la maj et
            // que le système l'a coupée, le dire tout de suite avec
            // la marche à suivre, pas le découvrir en draft.
            boolean wasOn=ctx.getSharedPreferences("state",Context.MODE_PRIVATE)
                .getBoolean("a11yWasOn",false);
            if(wasOn&&!A11yService.enabledInSettings(ctx))
                Toast.makeText(ctx,"Update installed, but Android turned "
                    +"accessibility off. Open Brawl Draft Overlay: "
                    +"App info, allow restricted settings, then turn "
                    +"accessibility back on.",Toast.LENGTH_LONG).show();
            else Toast.makeText(ctx,"Update installed",Toast.LENGTH_SHORT).show();
        }else if(status==PackageInstaller.STATUS_FAILURE_ABORTED){
            Toast.makeText(ctx,"Update canceled",Toast.LENGTH_SHORT).show();
        }else if(status!=-1){
            String msg=intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Toast.makeText(ctx,"Update failed"+(msg!=null?": "+msg:""),
                Toast.LENGTH_LONG).show();
        }
    }
}
