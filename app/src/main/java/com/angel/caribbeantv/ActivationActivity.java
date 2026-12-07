package com.angel.caribbeantv;
import android.app.*;import android.os.*;import android.content.*;import android.content.pm.ActivityInfo;import android.graphics.*;import android.view.*;import android.widget.*;import java.io.*;import java.util.*;import org.json.*;import com.angel.caribbean.license.*;import com.google.zxing.*;import com.google.zxing.common.BitMatrix;
/** Payment is verified manually by the owner; this offline edition has no bank/server integration. */
public final class ActivationActivity extends Activity {
 final BrandIntro intro=new BrandIntro();static final int IMPORT=41;LinearLayout page;EditText code;boolean codeMode;final Handler timer=new Handler();
 final Runnable refresh=()->{if(!isFinishing()&&!codeMode){showAccount();}};
 @Override public void onCreate(Bundle state){super.onCreate(state);setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);if(LicenseStore.active(this)&&!getIntent().getBooleanExtra("account",false)){watch();return;}showAccount();if(state==null&&!getIntent().getBooleanExtra("account",false)&&((App)getApplication()).prefs.getBoolean("animations",true))intro.show(this);}
 @Override protected void onPause(){timer.removeCallbacksAndMessages(null);intro.close();super.onPause();}
 @Override protected void onResume(){super.onResume();if(!isFinishing()&&page!=null&&!codeMode)showAccount();}
 @Override protected void onDestroy(){timer.removeCallbacksAndMessages(null);super.onDestroy();}
 void frame(String title){
  timer.removeCallbacksAndMessages(null);
  FrameLayout scene=new FrameLayout(this);
  ImageView backdrop=new ImageView(this);
  backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
  backdrop.setImageResource(R.drawable.caribbean_sunset);
  scene.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));
  ScrollView scroll=new ScrollView(this);
  scroll.setFillViewport(true);
  scroll.setBackgroundColor(0x42060921);
  scene.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
  page=U.col(this);
  page.setPadding(U.dp(this,24),U.dp(this,8),U.dp(this,24),U.dp(this,16));
  scroll.addView(page);
  FrameLayout header=new FrameLayout(this);
  LinearLayout brand=U.row(this);
  ImageView logo=new ImageView(this);
  logo.setImageResource(R.drawable.logo);
  brand.addView(logo,new LinearLayout.LayoutParams(U.dp(this,54),U.dp(this,54)));
  TextView name=U.heading(this,"CARIBBEAN TV",23);
  android.text.SpannableString wordmark=new android.text.SpannableString("CARIBBEAN TV");
  wordmark.setSpan(new android.text.style.ForegroundColorSpan(Glass.MINT),10,12,0);
  name.setText(wordmark);
  name.setPadding(U.dp(this,8),0,0,0);
  brand.addView(name);
  header.addView(brand,new FrameLayout.LayoutParams(-2,-1,Gravity.CENTER));
  header.addView(U.button(this,"←  Voltar",this::onBackPressed),
    new FrameLayout.LayoutParams(-2,U.dp(this,38),Gravity.START|Gravity.CENTER_VERTICAL));
  page.addView(header,new LinearLayout.LayoutParams(-1,U.dp(this,54)));
  if(!"Minha conta".equals(title)) {
   TextView heading=U.heading(this,title,29);
   heading.setGravity(Gravity.CENTER);
   page.addView(heading);
   U.gap(page,10);
  }
  setContentView(scene);
 }
 LinearLayout columns(LinearLayout left,LinearLayout right){
  LinearLayout row=U.row(this);
  row.setGravity(Gravity.TOP);
  LinearLayout.LayoutParams first=new LinearLayout.LayoutParams(0,-2,1);
  first.rightMargin=U.dp(this,12);
  row.addView(left,first);
  row.addView(right,new LinearLayout.LayoutParams(0,-2,1));
  return row;
 }
 LinearLayout panel(LinearLayout parent){LinearLayout p=U.col(this);U.pad(p,12);p.setBackground(Glass.panel(this,false));parent.addView(p,new LinearLayout.LayoutParams(-1,-2));return p;}
 void showAccount(){codeMode=false;if(LicenseStore.active(this)){success();return;}frame("Ative seu Caribbean TV");if(LicenseStore.expires(this)>0||LicenseStore.clockBlocked(this)||LicenseStore.kind(this)==ShortLicense.BLOCK){page.addView(U.text(this,LicenseStore.status(this),17,0xffffbba8));U.gap(page,12);}
 LinearLayout left=U.col(this),right=U.col(this);page.addView(columns(left,right));LinearLayout info=panel(left);info.addView(U.heading(this,"Plano de 90 dias",22));TextView price=U.heading(this,"R$ 50,00",46);price.setTextColor(Glass.MINT);info.addView(price);info.addView(U.text(this,"✓  Sem cobrança automática\n✓  Acesso após confirmação e ativação",14,Glass.MINT));U.gap(info,12);Properties p=LicenseStore.payment(this);info.addView(U.heading(this,p.getProperty("recipient","Angel Mora"),19));info.addView(U.text(this,"Banco "+p.getProperty("bank","Santander"),14,U.MUTED));info.addView(U.text(this,"WhatsApp: contato não configurado",16,Glass.MINT));info.addView(U.button(this,"Pedir teste grátis · 5 horas",()->contact(true)));info.addView(U.text(this,"Envie o ID ao responsável para receber seu código de 6 caracteres.",14,U.TEXT));
 LinearLayout pay=panel(right);TextView pix=U.heading(this,"Pague com Pix",22);pix.setGravity(Gravity.CENTER);pay.addView(pix);String payload=PixPayload.generate(p.getProperty("key"),p.getProperty("recipient"),p.getProperty("amount","50.00"));ImageView qr=new ImageView(this);qr.setScaleType(ImageView.ScaleType.FIT_CENTER);qr.setImageBitmap(qr(payload));pay.addView(qr,new LinearLayout.LayoutParams(-1,U.dp(this,128)));pay.addView(U.button(this,"Copiar Pix Copia e Cola",()->copy("Pix",payload)));pay.addView(U.text(this,"Confira o destinatário no banco antes de pagar.",11,U.MUTED));U.gap(left,8);idCard(left);U.gap(page,8);
 LinearLayout buttons=U.row(this);Button paid=U.button(this,"Ativar plano · 90 dias",this::enterCode);Glass.primary(paid);buttons.addView(paid,new LinearLayout.LayoutParams(0,U.dp(this,50),1));buttons.addView(U.button(this,"Ativar teste · 5 horas",this::enterCode),new LinearLayout.LayoutParams(0,U.dp(this,50),1));buttons.addView(U.button(this,"Como ativar",this::help),new LinearLayout.LayoutParams(0,U.dp(this,50),1));page.addView(buttons);paid.requestFocus();}
 void idCard(LinearLayout parent){LinearLayout row=U.row(this);U.pad(row,8);row.setBackground(Glass.panel(this,false));TextView id=U.heading(this,"ID desta instalação\n"+LicenseStore.id(this),17);row.addView(id,new LinearLayout.LayoutParams(0,-2,1));row.addView(U.button(this,"Copiar ID",()->copy("ID Caribbean TV",LicenseStore.id(this))));parent.addView(row,new LinearLayout.LayoutParams(-1,-2));parent.addView(U.button(this,"Enviar pelo WhatsApp",()->contact(false)));}
 void enterCode(){codeMode=true;frame("Já pagou? Insira sua ativação.");
 LinearLayout left=U.col(this),right=U.col(this);
 page.addView(columns(left,right));
 LinearLayout steps=panel(left);
 steps.addView(U.heading(this,"Como ativar",21));
 String[] stepLabels={"Faça o Pix ou solicite o teste grátis.","Envie seu ID ao responsável.","Receba e insira o código."};
 for(int index=0;index<stepLabels.length;index++){
  TextView step=U.text(this,(index+1)+".  "+stepLabels[index],15,U.TEXT);
  U.pad(step,8);
  step.setBackground(Glass.panel(this,false));
  U.gap(steps,5);
  steps.addView(step);
 }
 U.gap(left,8);
 idCard(left);
 LinearLayout form=panel(right);
 form.addView(U.heading(this,"Código de ativação",23));
 U.gap(form,8);code=new EditText(this);code.setTextColor(U.TEXT);code.setHintTextColor(U.MUTED);code.setHint("Ex.: A7K9MX");code.setSingleLine(true);code.setTextSize(28);code.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.AllCaps(),new android.text.InputFilter.LengthFilter(6)});code.setBackground(Glass.selector(this));U.pad(code,12);form.addView(code,new LinearLayout.LayoutParams(-1,U.dp(this,64)));U.gap(form,8);
 LinearLayout actions=U.row(this);actions.addView(U.button(this,"Colar",()->{ClipboardManager clip=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(clip.hasPrimaryClip())code.setText(ShortLicense.normalize(clip.getPrimaryClip().getItemAt(0).coerceToText(this).toString()));}));actions.addView(U.button(this,"Importar .ctv",this::importFile));Button activate=U.button(this,"Ativar acesso",()->apply(code.getText().toString()));form.addView(actions);Glass.primary(activate);form.addView(activate,new LinearLayout.LayoutParams(-1,U.dp(this,48)));U.gap(form,6);form.addView(U.button(this,"Voltar à minha conta",this::showAccount));U.gap(page,8);page.addView(U.text(this,"A ativação exige o código emitido pelo responsável. O pagamento não é detectado automaticamente.",13,U.MUTED));code.requestFocus();}
 void apply(String token){try{LicenseStore.activate(this,token);showAccount();}catch(Exception error){U.message(this,"Ativação não concluída",error.getMessage());}}
 void success(){codeMode=false;frame("Minha conta");LinearLayout box=panel(page);box.setGravity(Gravity.CENTER_HORIZONTAL);TextView check=U.heading(this,"✓",30);check.setTextColor(Glass.MINT);box.addView(check);box.addView(U.heading(this,"Acesso liberado!",29));box.addView(U.text(this,LicenseStore.kind(this)==ShortLicense.TRIAL?"Seu teste gratuito está ativo.":"Seu plano está ativo.",17,Glass.MINT));U.gap(box,12);LinearLayout details=panel(box);TextView status=U.text(this,LicenseStore.status(this),18,U.TEXT);status.setGravity(Gravity.CENTER);details.addView(status);box.addView(U.text(this,"WhatsApp: contato não configurado",16,Glass.MINT));U.gap(box,12);Button play=U.button(this,"▶  Começar a assistir",this::watch);Glass.primary(play);box.addView(play,new LinearLayout.LayoutParams(-1,U.dp(this,46)));box.addView(U.button(this,"Renovar / inserir outro código",this::enterCode));box.addView(U.button(this,"Falar com o responsável",()->contact(false)));if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)box.addView(U.button(this,"Ativar avisos de vencimento",()->requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42)));
 U.gap(page,12);idCard(page);page.addView(U.text(this,"Após ativar, o ID muda para impedir a reutilização do mesmo código. Para renovar, envie o ID atual. Limpar os dados ou reinstalar pode exigir nova ativação.",12,U.MUTED));LicenseReminder.schedule(this);timer.postDelayed(refresh,60000);play.requestFocus();}
 void contact(boolean trial){Toast.makeText(this,"Contato não configurado nesta versão.",Toast.LENGTH_LONG).show();}
 void watch(){if(!LicenseStore.active(this)){showAccount();return;}startActivity(new Intent(this,TvActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();}
 void help(){U.message(this,"Como ativar","1. Envie seu ID de 6 caracteres ao responsável.\n2. Para o plano de 90 dias, faça o Pix de R$ 50,00 e aguarde a conferência.\n3. Para testar, peça seu código gratuito de 5 horas pelo WhatsApp.\n4. Digite o código de 6 caracteres recebido.\n\nO prazo começa na ativação. Não há cobrança automática. Ao vencer, a reprodução é bloqueada até renovar. Uma renovação de plano ativo acrescenta 90 dias ao vencimento. Teste gratuito: uma vez por instalação.");}
 void copy(String title,String value){((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(title,value));Toast.makeText(this,"Copiado",Toast.LENGTH_SHORT).show();}
 void importFile(){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),IMPORT);}catch(ActivityNotFoundException error){U.message(this,"Importação indisponível","Digite os 6 caracteres do código.");}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=IMPORT||result!=RESULT_OK||data==null||data.getData()==null)return;try(InputStream in=getContentResolver().openInputStream(data.getData());ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] bytes=new byte[512];for(int n;(n=in.read(bytes))!=-1;){out.write(bytes,0,n);if(out.size()>4096)throw new IOException("Arquivo maior que o permitido");}JSONObject license=new JSONObject(out.toString("UTF-8"));if(!LicenseStore.id(this).equals(ShortLicense.normalize(license.getString("installation"))))throw new IOException("Este arquivo pertence a outro ID");apply(license.getString("token"));}catch(Exception error){U.message(this,"Arquivo não reconhecido",error.getMessage());}}
 static Bitmap qr(String text){try{BitMatrix matrix=new MultiFormatWriter().encode(text,BarcodeFormat.QR_CODE,480,480);int[] pixels=new int[480*480];for(int y=0;y<480;y++)for(int x=0;x<480;x++)pixels[y*480+x]=matrix.get(x,y)?Color.BLACK:Color.WHITE;return Bitmap.createBitmap(pixels,480,480,Bitmap.Config.ARGB_8888);}catch(Exception error){throw new IllegalArgumentException("Não foi possível gerar o QR",error);}}
 @Override public void onBackPressed(){if(codeMode){showAccount();return;}if(LicenseStore.active(this)){watch();return;}new AlertDialog.Builder(this).setTitle("Sair do Caribbean TV?").setNegativeButton("Cancelar",null).setPositiveButton("Sair",(d,w)->finish()).show();}
}
