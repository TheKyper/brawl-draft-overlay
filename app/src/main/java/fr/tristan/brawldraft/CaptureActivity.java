package fr.tristan.brawldraft;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.widget.Toast;

/** Demande la permission système de capture d'écran, transmet le jeton au service. */
public class CaptureActivity extends Activity {
    protected void onCreate(Bundle b){
        super.onCreate(b);
        MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(m.createScreenCaptureIntent(),42);
    }
    protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==42&&res==RESULT_OK&&data!=null){
            Intent i=new Intent(this,OverlayService.class);
            i.setAction("capture-grant");
            i.putExtra("resultCode",res);i.putExtra("data",data);
            startForegroundService(i);
            Toast.makeText(this,"Capture allowed, reading…",
                Toast.LENGTH_LONG).show();
        }else{
            Intent i=new Intent(this,OverlayService.class);
            i.setAction("capture-denied");
            startForegroundService(i);
            Toast.makeText(this,"Capture denied: tap \u201cRead screen\u201d again and accept",
                Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
