package com.angel.caribbeantv;
import android.app.*;import android.content.*;import android.view.*;import androidx.media3.common.*;import androidx.media3.effect.*;import java.util.*;
/** Real GPU Lanczos resampling, optional, with no claimed AI or native-detail recovery. */
final class VideoEnhancement {
 static boolean supports4k(Context c){try{ActivityManager a=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);Display d=((WindowManager)c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();return !a.isLowRamDevice()&&a.getMemoryClass()>=192&&Math.max(d.getMode().getPhysicalWidth(),d.getMode().getPhysicalHeight())>=3840;}catch(Exception ignored){return false;}}
 static int effectiveMode(int requested,boolean hdr,boolean fourK){if(hdr)return 0;return requested==2?(fourK?2:1):requested==1?1:0;}
 static List<Effect> effects(Context c,Format format,int requested){boolean hdr=format!=null&&format.colorInfo!=null&&(format.colorInfo.colorTransfer==C.COLOR_TRANSFER_ST2084||format.colorInfo.colorTransfer==C.COLOR_TRANSFER_HLG);int mode=effectiveMode(requested,hdr,supports4k(c));if(mode==0)return Collections.emptyList();int width=mode==2?3840:1920,height=mode==2?2160:1080;if(format!=null&&format.width>=width&&format.height>=height)return Collections.emptyList();return Collections.singletonList(LanczosResample.scaleToFit(width,height));}
}
