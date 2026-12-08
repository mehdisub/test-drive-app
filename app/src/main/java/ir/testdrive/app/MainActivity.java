package ir.testdrive.app;

import static ir.testdrive.app.Content.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.util.Base64;

/** Native and WebView typography uses bundled OFL-licensed Vazirmatn fonts. */
public class MainActivity extends Activity {
 private static final int BG=0xff101114, CARD=0xff1d2027, TEXT=0xfff3f4f6, MUTED=0xffadb4c2, ACCENT=0xffff6774;
 private Typeface regular, medium, semiBold, bold;
 private void initFonts(){regular=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-Regular.ttf");medium=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-Medium.ttf");semiBold=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-SemiBold.ttf");bold=Typeface.createFromAsset(getAssets(),"fonts/Vazirmatn-Bold.ttf");}
 private WebView web; private ProgressBar progress; private FrameLayout body;
 private LinearLayout header, nav, nativePage, errorPage; private ScrollView scroll;
 private TextView pageTitle; private boolean webActive=false, loadFailed=false;
 private String section="home", currentUrl="", currentTitle="", failedUrl="";
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),0xff343944);return d;}
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(size>=21?bold:regular);t.setGravity(Gravity.RIGHT);t.setTextDirection(View.TEXT_DIRECTION_RTL);t.setLineSpacing(dp(4),1.1f);return t;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private void space(LinearLayout parent,int height){parent.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
 private Button button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setTextColor(TEXT);b.setTextSize(15);b.setTypeface(medium);b.setTextDirection(View.TEXT_DIRECTION_RTL);b.setGravity(Gravity.CENTER);b.setAllCaps(false);b.setMinHeight(dp(48));b.setBackground(bg(0xff823a47,16));b.setPadding(dp(16),dp(12),dp(16),dp(12));b.setOnClickListener(v->action.run());return b;}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);initFonts();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  LinearLayout root=column();root.setBackgroundColor(BG);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(12),dp(4),dp(12),dp(4));
  header.setPadding(dp(12),dp(10),dp(12),dp(10));
  pageTitle=text("تست درایو",17,TEXT);pageTitle.setTypeface(bold);pageTitle.setMaxLines(2);header.addView(pageTitle,new LinearLayout.LayoutParams(0,-2,1));
  header.addView(tool("خانه",false,()->navigate("home")));
  header.addView(tool("تازه‌سازی",true,()->{if(webActive)confirm("صفحه دوباره بارگذاری شود؟ پاسخ‌های ثبت‌نشده ممکن است از دست بروند.",()->load(currentUrl,currentTitle));else showSection(section);}));root.addView(header);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));progress.setVisibility(View.GONE);
  body=new FrameLayout(this);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  web=new WebView(this);web.setBackgroundColor(BG);body.addView(web,new FrameLayout.LayoutParams(-1,-1));
  scroll=new ScrollView(this);scroll.setFillViewport(true);nativePage=column();nativePage.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(nativePage);body.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
  errorPage=column();errorPage.setGravity(Gravity.CENTER);errorPage.setPadding(dp(24),dp(24),dp(24),dp(24));errorPage.setBackgroundColor(BG);
  TextView errorTitle=text("صفحه باز نشد",23,TEXT);errorPage.addView(errorTitle);space(errorPage,12);errorPage.addView(text("اینترنت یا دسترسی سایت را بررسی کنید و دوباره تلاش کنید. در صورت مشکل امنیتی، اتصال برقرار نمی‌شود.",15,MUTED));space(errorPage,16);
  errorPage.addView(button("تلاش مجدد",()->load(failedUrl,currentTitle)));errorPage.addView(button("بازگشت به خانه",()->showSection("home")));body.addView(errorPage,new FrameLayout.LayoutParams(-1,-1));errorPage.setVisibility(View.GONE);
  nav=new LinearLayout(this);nav.setPadding(dp(4),dp(6),dp(4),dp(6));nav.setBackgroundColor(CARD);root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
  setupWeb();setContentView(root);
  if(state!=null){section=state.getString("section","home");showSection(section);if(state.getBoolean("webActive",false)){String url=state.getString("url","");if(trusted(Uri.parse(url))&&!isPurchase(Uri.parse(url))){currentUrl=url;currentTitle=state.getString("title","تست درایو");showWeb();if(web.restoreState(state)==null)load(url,currentTitle);}}}else showSection("home");
 }
 private View tool(String label,boolean refresh,Runnable action){
  LinearLayout tile=column();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(6),dp(5),dp(6),dp(5));
  tile.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ff6774),bg(0xff26232b,16),bg(Color.WHITE,16)));
  tile.addView(new ToolbarIcon(refresh),new LinearLayout.LayoutParams(dp(24),dp(24)));
  TextView caption=text(label,12,MUTED);caption.setTypeface(medium);caption.setGravity(Gravity.CENTER);caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);tile.addView(caption);
  tile.setContentDescription(label);tile.setFocusable(true);tile.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(64),dp(58));lp.setMargins(dp(4),0,dp(4),0);tile.setLayoutParams(lp);return tile;
 }
 private class ToolbarIcon extends View {
  private final boolean refresh;private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
  ToolbarIcon(boolean refresh){super(MainActivity.this);this.refresh=refresh;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=Math.min(getWidth(),getHeight())/26f;c.scale(scale,scale);pen.setColor(ACCENT);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.8f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
   Path p=new Path();if(refresh){c.drawArc(new RectF(-8,-8,8,8),-45,290,false,pen);p.moveTo(2,-8);p.lineTo(7,-6);p.lineTo(8,-11);}else{p.moveTo(-10,-1);p.lineTo(0,-9);p.lineTo(10,-1);p.moveTo(-7,-3);p.lineTo(-7,9);p.lineTo(-2,9);p.lineTo(-2,3);p.lineTo(3,3);p.lineTo(3,9);p.lineTo(7,9);p.lineTo(7,-3);}c.drawPath(p,pen);c.restore();
  }
 }
 private View homeTile(String title,String sub,Runnable action){
  LinearLayout t=column();t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(14),dp(16),dp(14),dp(16));t.setMinimumHeight(dp(96));t.setBackground(bg(CARD,18));
  TextView tt=text(title,16,TEXT);tt.setTypeface(semiBold);t.addView(tt);space(t,4);t.addView(text(sub,12,MUTED));
  t.setFocusable(true);t.setContentDescription(title);t.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),0,dp(4),dp(10));t.setLayoutParams(lp);return t;
 }
 private void drawNav(){
  nav.removeAllViews();String[] ids={"home","exams","signs","training"}, names={"خانه","آزمون‌ها","تابلوها","آموزش"};
  for(int i=0;i<ids.length;i++){final String id=ids[i];TextView item=text(names[i],13,(section.equals(id)||(section.endsWith("List")&&id.equals("exams")))?ACCENT:MUTED);item.setTypeface(medium);item.setGravity(Gravity.CENTER);item.setMinHeight(dp(52));item.setBackground(bg((section.equals(id)||(section.endsWith("List")&&id.equals("exams")))?0xff36252d:CARD,14));item.setContentDescription(names[i]);item.setFocusable(true);item.setOnClickListener(v->navigate(id));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);nav.addView(item,lp);}
 }
 private void navigate(String id){Runnable next=()->{if(id.equals("signs")){section=id;load(URLS[3],"تست تابلوها و علائم رانندگی");}else showSection(id);};if(webActive)confirm("از صفحه فعلی خارج می‌شوید؟ پاسخ‌های ثبت‌نشده آزمون ممکن است از دست بروند.",next);else next.run();}
 private void confirm(String message,Runnable action){showFontDialog(new AlertDialog.Builder(this).setMessage(message).setPositiveButton("ادامه",(d,w)->action.run()).setNegativeButton("انصراف",null).create());}
 private void card(int index,String subtitle){
  LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(16),dp(14),dp(16));c.setMinimumHeight(dp(94));c.setBackground(bg(CARD,18));
  TextView badge=text(index==1||index==8?"★":index==3?"△":"›",28,ACCENT);badge.setGravity(Gravity.CENTER);badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);c.addView(badge,new LinearLayout.LayoutParams(dp(42),dp(48)));
  LinearLayout words=column();words.setPadding(dp(8),0,dp(8),0);TextView cardTitle=text(TITLES[index],16,TEXT);cardTitle.setTypeface(semiBold);words.addView(cardTitle);words.addView(text(subtitle,12,MUTED));c.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  TextView arrow=text("‹",25,MUTED);arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);c.addView(arrow);c.setFocusable(true);c.setContentDescription(TITLES[index]);c.setOnClickListener(v->{if(index==0||index==2)showSection(index==0?"carList":"motorList");else load(URLS[index],TITLES[index]);});
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);nativePage.addView(c,lp);
 }
 private void heading(String title,String description){nativePage.addView(text(title,24,TEXT));space(nativePage,8);nativePage.addView(text(description,14,MUTED));space(nativePage,20);}
 private void showSection(String id){
  web.stopLoading();webActive=false;section=id;web.setVisibility(View.GONE);errorPage.setVisibility(View.GONE);progress.setVisibility(View.GONE);scroll.setVisibility(View.VISIBLE);nativePage.removeAllViews();pageTitle.setText("تست درایو");
  if(id.equals("carList")||id.equals("motorList")){renderCatalog(id.equals("motorList"));return;}
  if(id.equals("home")){
   LinearLayout banner=new LinearLayout(this);banner.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);banner.setGravity(Gravity.CENTER_VERTICAL);banner.setPadding(dp(18),dp(20),dp(18),dp(20));banner.setBackground(bg(0xff26232b,24));
   try{byte[] bytes=Base64.decode(LOGO,Base64.DEFAULT);ImageView logo=new ImageView(this);logo.setBackground(bg(0xff2bb0b5,14));logo.setClipToOutline(true);logo.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));logo.setContentDescription("نشان تست درایو");banner.addView(logo,new LinearLayout.LayoutParams(dp(58),dp(58)));}catch(Exception ignored){}
   LinearLayout copy=column();copy.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);copy.setPadding(dp(12),0,0,0);copy.addView(text("همراه تمرین آیین‌نامه",21,TEXT));copy.addView(text("آزمون، علائم و آموزش رانندگی",13,MUTED));banner.addView(copy,new LinearLayout.LayoutParams(0,-2,1));nativePage.addView(banner);space(nativePage,24);
   heading("برای آزمون آماده‌ای؟","از آزمون‌های اصلی شروع کن یا اول تابلوها را مرور کن.");nativePage.addView(button("شرکت در آزمون آیین‌نامه اصلی ۱۴۰۵",()->showSection("carList")));space(nativePage,20);
   LinearLayout grid1=new LinearLayout(this);grid1.addView(homeTile("آزمون خودرو","فهرست آزمون‌های اصلی",()->showSection("carList")));grid1.addView(homeTile("آزمون موتور","تمرین آیین‌نامه موتورسیکلت",()->showSection("motorList")));nativePage.addView(grid1);
   LinearLayout grid2=new LinearLayout(this);grid2.addView(homeTile("تابلوها و علائم","تست تخصصی علائم رانندگی",()->load(URLS[3],"تست تابلوها و علائم رانندگی")));grid2.addView(homeTile("آموزش","نکات آزمون شهری",()->showSection("training")));nativePage.addView(grid2);
   space(nativePage,12);nativePage.addView(text("خرید بسته‌ها (در مرورگر)",16,TEXT));space(nativePage,8);
   card(1,"خرید بسته خودرو در مرورگر گوشی");card(8,"خرید بسته موتور در مرورگر گوشی");
  }else if(id.equals("exams")){heading("آزمون‌های آیین‌نامه","آزمون‌ها با سؤال‌ها، پاسخ‌ها و کارنامه فعلی سایت اجرا می‌شوند.");card(0,"آزمون‌های اصلی خودرو");card(2,"آزمون‌های موتورسیکلت");card(1,"خرید بسته خودرو در مرورگر گوشی");card(8,"خرید بسته موتور در مرورگر گوشی");}
  else if(id.equals("training")){heading("آموزش رانندگی","نکات قبولی و آموزش‌های کاربردی تست درایو");for(int i=4;i<8;i++)card(i,"مطالعه آموزش در سایت");}
  else {heading("تابلوها و علائم","تست تخصصی تابلوهای رانندگی");card(3,"باز کردن آزمون تابلوها");}
  space(nativePage,12);nativePage.addView(text("اجرای آزمون‌ها و مشاهده آموزش‌های سایت به اینترنت نیاز دارد. اطلاعات نتیجه آزمون در سایت نمایش داده می‌شود.",12,MUTED));drawNav();scroll.scrollTo(0,0);
 }
 private String fa(int n){String x=String.valueOf(n);StringBuilder b=new StringBuilder();for(char c:x.toCharArray())b.append((char)('۰'+c-'0'));return b.toString();}
 private void renderCatalog(boolean motor){
  String[] links=motor?MOTOR_EXAMS:CAR_EXAMS;
  String name=motor?"موتور سیکلت":"اصلی خودرو";
  pageTitle.setText("آزمون‌های "+name);
  LinearLayout hero=column();hero.setPadding(dp(20),dp(20),dp(20),dp(20));hero.setBackground(bg(0xff30242e,24));
  TextView tag=text("آیین‌نامه ۱۴۰۵  •  "+fa(links.length)+" آزمون",13,ACCENT);hero.addView(tag);space(hero,10);
  TextView title=text("مسیر آمادگی تو از اینجا شروع می‌شه",23,TEXT);title.setTypeface(bold);hero.addView(title);space(hero,8);
  hero.addView(text("یک آزمون انتخاب کن و مهارتت را محک بزن. سؤال‌ها و نتیجه در سایت نمایش داده می‌شوند.",14,MUTED));nativePage.addView(hero);space(nativePage,22);
  heading("آزمون‌های "+name,"فهرست شماره‌گذاری‌شده • انتخاب و شروع تمرین");
  for(int i=0;i<links.length;i++){
   final String url=links[i];final String titleText="آزمون آیین‌نامه "+name+" "+fa(i+1);
   boolean available=!url.equals("https://test-drive.ir/");
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(16),dp(14),dp(16));row.setBackground(bg(CARD,20));
   TextView number=text(fa(i+1),21,ACCENT);number.setTypeface(semiBold);number.setGravity(Gravity.CENTER);number.setBackground(bg(0xff36252d,14));row.addView(number,new LinearLayout.LayoutParams(dp(52),dp(52)));
   LinearLayout words=column();words.setPadding(dp(12),0,dp(12),0);TextView label=text(titleText,16,TEXT);label.setTypeface(semiBold);words.addView(label);words.addView(text(available?"آماده‌ای؟ شروع آزمون  ←":"لینک این آزمون در سایت نیاز به اصلاح دارد",12,available?MUTED:ACCENT));row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   row.setContentDescription(titleText);row.setFocusable(available);if(available)row.setOnClickListener(v->{web.clearHistory();load(url,titleText);});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);nativePage.addView(row,lp);
  }
  space(nativePage,10);nativePage.addView(button("بازگشت به انتخاب آزمون",()->showSection("exams")));drawNav();scroll.scrollTo(0,0);
 }
 private void styleDialog(View view){if(view instanceof TextView){TextView t=(TextView)view;t.setTypeface(view instanceof Button?medium:regular);t.setTextDirection(View.TEXT_DIRECTION_RTL);t.setTextSize(16);}if(view instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)view;g.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);for(int i=0;i<g.getChildCount();i++)styleDialog(g.getChildAt(i));}}
 private void showFontDialog(AlertDialog dialog){dialog.show();styleDialog(dialog.getWindow().getDecorView());TextView title=dialog.findViewById(getResources().getIdentifier("alertTitle","id","android"));if(title!=null){title.setTypeface(bold);title.setTextSize(20);}}
 private void hideSiteHeader(WebView view,String url){
  if(!trusted(Uri.parse(url)))return;
  String js="(function(){var s=document.getElementById('app-hide-header');if(!s){s=document.createElement('style');s.id='app-hide-header';(document.head||document.documentElement).appendChild(s);}s.textContent='header,nav,[role=navigation],[class*=\"header\" i],[class*=\"navbar\" i],[id*=\"header\" i],.app-banner{display:none !important}';})()";
  view.evaluateJavascript(js,null);
 }
 private void applyWebFonts(WebView view,String url){
  if(!trusted(Uri.parse(url)))return;
  try(java.io.InputStream in=getAssets().open("web-typography.css");java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
   byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
   String css=out.toString("UTF-8");
   view.evaluateJavascript("(function(){var s=document.getElementById('app-vazirmatn');if(!s){s=document.createElement('style');s.id='app-vazirmatn';(document.head||document.documentElement).appendChild(s);}s.textContent="+org.json.JSONObject.quote(css)+";document.documentElement.lang='fa';document.documentElement.dir='rtl';})()",null);
  }catch(java.io.IOException e){android.util.Log.w("TestDrive","Bundled typography unavailable",e);}
 }
 private void showWeb(){webActive=true;scroll.setVisibility(View.GONE);errorPage.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);pageTitle.setText(currentTitle);drawNav();}
 private void load(String url,String title){Uri uri=Uri.parse(url);if(isPurchase(uri)){purchase(uri);return;}if(!trusted(uri)){external(uri);return;}currentUrl=url;currentTitle=title;failedUrl=url;loadFailed=false;showWeb();progress.setVisibility(View.VISIBLE);web.loadUrl(url);}
 private boolean trusted(Uri uri){return "https".equalsIgnoreCase(uri.getScheme())&&("test-drive.ir".equalsIgnoreCase(uri.getHost())||"www.test-drive.ir".equalsIgnoreCase(uri.getHost()));}
 private boolean route(Uri uri){if(isPurchase(uri)){purchase(uri);return true;}if(trusted(uri)){currentUrl=uri.toString();return false;}String host=uri.getHost();if(host!=null&&(host.equalsIgnoreCase("zarinpal.com")||host.toLowerCase(java.util.Locale.ROOT).endsWith(".zarinpal.com"))){showFontDialog(new AlertDialog.Builder(this).setTitle("شروع خرید در مرورگر").setItems(new String[]{"بسته طلایی خودرو","بسته طلایی موتور"},(d,w)->purchase(Uri.parse(w==0?GOLD_CAR:GOLD_MOTOR))).setNegativeButton("انصراف",null).create());return true;}external(uri);return true;}
 private boolean isPurchase(Uri uri){if(!trusted(uri))return false;String path=uri.getPath();if(path==null)return false;path=path.replaceAll("/+$","");return path.equals(Uri.parse(GOLD_CAR).getPath().replaceAll("/+$",""))||path.equals(Uri.parse(GOLD_MOTOR).getPath().replaceAll("/+$",""));}
 private void purchase(Uri uri){confirm("صفحه بسته طلایی در مرورگر گوشی باز می‌شود. ورود به حساب، شروع خرید و پرداخت را همان‌جا انجام دهید. برای مشاهده فایل خریداری‌شده نیز به همان مرورگر برگردید.",()->{try{Intent browser=new Intent(Intent.ACTION_VIEW,uri);browser.addCategory(Intent.CATEGORY_BROWSABLE);browser.setSelector(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER));startActivity(browser);}catch(Exception noDefault){try{startActivity(new Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));}catch(Exception missing){Toast.makeText(this,"مرورگر گوشی را نصب یا فعال کنید",Toast.LENGTH_LONG).show();}}});}
 private void download(Uri uri){
  String scheme=uri.getScheme();
  if(!"https".equalsIgnoreCase(scheme)){Toast.makeText(this,"این نوع لینک دانلود پشتیبانی نمی‌شود",Toast.LENGTH_LONG).show();return;}
  confirm("برای دانلود فایل، لینک در مرورگر گوشی باز می‌شود. اگر فایل نیاز به ورود دارد، در همان مرورگر وارد حساب شوید.",()->{
   try{Intent browser=new Intent(Intent.ACTION_VIEW,uri);browser.addCategory(Intent.CATEGORY_BROWSABLE);browser.setSelector(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER));startActivity(browser);}
   catch(Exception e){Toast.makeText(this,"مرورگری برای دانلود پیدا نشد",Toast.LENGTH_LONG).show();}
  });
 }
 private void external(Uri uri){String scheme=uri.getScheme();if(!"https".equalsIgnoreCase(scheme)&&!"http".equalsIgnoreCase(scheme)&&!"tel".equalsIgnoreCase(scheme)&&!"mailto".equalsIgnoreCase(scheme)){Toast.makeText(this,"این نوع پیوند پشتیبانی نمی‌شود",Toast.LENGTH_LONG).show();return;}
  confirm("این پیوند خارج از اپ باز می‌شود:\n"+(uri.getHost()==null?uri.toString():uri.getHost())+"\nفقط در صورت اعتماد به مقصد ادامه دهید.",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));}catch(Exception e){Toast.makeText(this,"برنامه‌ای برای باز کردن پیوند پیدا نشد",Toast.LENGTH_LONG).show();}});
 }
 private void fail(String url){loadFailed=true;failedUrl=url;progress.setVisibility(View.GONE);if(webActive)errorPage.setVisibility(View.VISIBLE);}
 private void setupWeb(){
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);CookieManager.getInstance().setAcceptCookie(true);
  web.setWebChromeClient(new WebChromeClient(){@Override public void onProgressChanged(WebView v,int n){progress.setProgress(n);progress.setVisibility(webActive&&!loadFailed&&n<100?View.VISIBLE:View.GONE);}});
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    Uri uri=r.getUrl();String path=uri.getPath();
    if(trusted(uri)&&path!=null&&path.startsWith("/__app_fonts__/")){
     String name=path.substring("/__app_fonts__/".length());
     if(!name.matches("Vazirmatn-(Regular|Medium|SemiBold|Bold)\\.ttf"))return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));
     try{return new WebResourceResponse("font/ttf",null,getAssets().open("fonts/"+name));}catch(java.io.IOException e){return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));}
    }
    return super.shouldInterceptRequest(v,r);
   }
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()?route(r.getUrl()):false;}
   @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return route(Uri.parse(url));}
   @Override public void onPageStarted(WebView v,String url,Bitmap icon){if(trusted(Uri.parse(url))){currentUrl=url;failedUrl=url;}loadFailed=false;if(webActive){errorPage.setVisibility(View.GONE);progress.setVisibility(View.VISIBLE);}}
   @Override public void onPageFinished(WebView v,String url){progress.setVisibility(View.GONE);applyWebFonts(v,url);hideSiteHeader(v,url);}
   @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())fail(r.getUrl().toString());}
   @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){if(r.isForMainFrame()&&e.getStatusCode()>=500)fail(r.getUrl().toString());}
   @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){String u=currentUrl;progress.setVisibility(View.GONE);if(v==web){ViewGroup p=(ViewGroup)web.getParent();int i=p.indexOfChild(web);ViewGroup.LayoutParams lp=web.getLayoutParams();p.removeView(web);web.destroy();web=new WebView(MainActivity.this);web.setBackgroundColor(BG);setupWeb();p.addView(web,i,lp);if(webActive&&u!=null&&trusted(Uri.parse(u)))fail(u);}return true;}
   @Override public void onReceivedSslError(WebView v,SslErrorHandler handler,SslError e){handler.cancel();fail(e.getUrl());}
  });web.setDownloadListener((url,ua,cd,mime,len)->download(Uri.parse(url)));
 }
 private void back(){if(webActive){confirm("بازگشت از صفحه فعلی؟ پاسخ‌های ثبت‌نشده آزمون ممکن است از دست بروند.",()->{if(section.endsWith("List"))showSection(section);else if(!loadFailed&&web.canGoBack())web.goBack();else showSection(section);});}else if(!section.equals("home"))showSection("home");else finish();}
 @Override public void onBackPressed(){back();}
 @Override protected void onSaveInstanceState(Bundle out){out.putString("section",section);out.putBoolean("webActive",webActive);out.putString("url",currentUrl);out.putString("title",currentTitle);web.saveState(out);super.onSaveInstanceState(out);}
 @Override protected void onPause(){web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
 @Override protected void onDestroy(){web.stopLoading();web.destroy();super.onDestroy();}
}
