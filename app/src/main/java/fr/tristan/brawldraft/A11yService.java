package fr.tristan.brawldraft;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import android.os.Build;
import android.provider.Settings;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;

/**
 * V16 : service d'accessibilité OPTIONNEL (Tristan a dit oui le
 * 27 décembre 2026). Android redemande le consentement MediaProjection à
 * chaque session de capture, impossible à autoriser une fois pour toutes.
 * Ce service permet de prendre une capture via
 * AccessibilityService.takeScreenshot() (Android 11+) uniquement quand
 * Tristan appuie sur « Lire l'écran » ou un scan : plus de demande système.
 * Aucune lecture de l'arbre de vues (canRetrieveWindowContent=false),
 * aucune capture en arrière-plan, OCR local comme avant.
 * Si le service n'est pas activé, OverlayService garde le mode capture
 * classique MediaProjection en secours.
 */
public class A11yService extends AccessibilityService {
    static volatile A11yService instance;

    public interface ShotCallback {
        void ok(Bitmap bmp);
        void fail(String reason, boolean retryable);
    }

    protected void onServiceConnected(){instance=this;}
    public void onAccessibilityEvent(AccessibilityEvent e){/* rien à surveiller */}
    public void onInterrupt(){}
    public boolean onUnbind(android.content.Intent i){
        if(instance==this)instance=null;
        return super.onUnbind(i);
    }
    public void onDestroy(){
        if(instance==this)instance=null;
        super.onDestroy();
    }

    /** Service connecté et capture possible (Android 11+). */
    public static boolean active(){
        return instance!=null&&Build.VERSION.SDK_INT>=30;
    }

    /** Activé dans les réglages Android, même si pas encore connecté. */
    public static boolean enabledInSettings(Context ctx){
        if(active())return true;
        try{
            String list=Settings.Secure.getString(ctx.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if(list==null)return false;
            String pkg=ctx.getPackageName();
            for(String s:list.split(":")){
                String t=s.trim();
                if(t.equals(pkg+"/"+A11yService.class.getName())
                        ||t.equals(pkg+"/.A11yService"))return true;
            }
        }catch(Exception ignored){}
        return false;
    }

    /** Une capture, à la demande uniquement. false si service inactif. */
    public static boolean shoot(final ShotCallback cb){
        A11yService svc=instance;
        if(svc==null||Build.VERSION.SDK_INT<30)return false;
        try{
            svc.takeScreenshot(Display.DEFAULT_DISPLAY,svc.getMainExecutor(),
                new TakeScreenshotCallback(){
                    public void onSuccess(ScreenshotResult result){
                        Bitmap copy=null;
                        HardwareBuffer hb=result.getHardwareBuffer();
                        try{
                            Bitmap hw=Bitmap.wrapHardwareBuffer(hb,result.getColorSpace());
                            if(hw!=null)copy=hw.copy(Bitmap.Config.ARGB_8888,false);
                        }catch(Exception ignored){}
                        finally{if(hb!=null)hb.close();}
                        if(copy!=null)cb.ok(copy);
                        else cb.fail("screenshot image unreadable",true);
                    }
                    public void onFailure(int errorCode){
                        // Codes AccessibilityService.ERROR_TAKE_SCREENSHOT_*
                        switch(errorCode){
                            case 3: // INTERVAL_TIME_SHORT : Android limite à ~1 capture/s
                                cb.fail("screenshot taken too soon after the previous one",true);
                                break;
                            case 2: // NO_ACCESSIBILITY_ACCESS
                                cb.fail("the accessibility service no longer has access "
                                    +"(turned off in settings?)",false);
                                break;
                            default:
                                cb.fail("screenshot denied by Android (code "+errorCode+")",true);
                        }
                    }
                });
            return true;
        }catch(Exception e){
            cb.fail("screenshot failed ("+e.getMessage()+")",true);
            return true;
        }
    }
}
