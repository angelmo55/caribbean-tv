package com.angel.caribbeantv;
import android.content.Context;import java.util.List;
import com.google.android.gms.cast.CastMediaControlIntent;
import com.google.android.gms.cast.framework.*;
public final class LumaCastOptions implements OptionsProvider {
 @Override public CastOptions getCastOptions(Context context){return new CastOptions.Builder().setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID).setEnableReconnectionService(false).setResumeSavedSession(true).build();}
 @Override public List<SessionProvider> getAdditionalSessionProviders(Context context){return null;}
}
