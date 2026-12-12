package com.riri.planner;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BLUE=Color.rgb(109,151,187), GREEN=Color.rgb(121,167,143), GOLD=Color.rgb(207,167,97), PURPLE=Color.rgb(165,141,187), INK=Color.rgb(48,61,68);
    private LinearLayout root,body;
    private LocalDate day=LocalDate.now();
    private JSONArray events=new JSONArray();
    private JSONObject reviews=new JSONObject();
    private SharedPreferences prefs;
    private Handler handler=new Handler();
    private long focusUntil=0; private boolean delaying=false;
    private final String[] cats={"学习","工作","生活","运动","休闲","娱乐"};
    private final String[] statuses={"未完成","部分完成","已完成"};
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(237,243,240));getWindow().setNavigationBarColor(Color.WHITE); getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);prefs=getSharedPreferences("riri",MODE_PRIVATE);try{events=new JSONArray(prefs.getString("events","[]"));reviews=new JSONObject(prefs.getString("reviews","{}"));}catch(Exception ignored){} show("日程");}
    private void save(){prefs.edit().putString("events",events.toString()).putString("reviews",reviews.toString()).apply();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(INK);t.setTextSize(size);if(bold)t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private LinearLayout column(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);return c;}
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(0);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
    private void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextSize(13);b.setTextColor(INK);b.setOnClickListener(v->action.run());return b;}
    private void heading(String s){TextView t=text(s,19,true);body.addView(t);gap(body,10);}
    private void show(String page){
        root=column();root.setBackgroundColor(Color.rgb(250,251,249));setContentView(root);
        TextView brand=text("日日   ·   "+page,22,true);pad(brand,18);root.addView(brand);
        ScrollView scroll=new ScrollView(this);body=column();body.setPadding(dp(16),0,dp(16),dp(24));scroll.setFillViewport(true);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(page.equals("日程"))daily();else if(page.equals("周历"))weekly();else if(page.equals("专注"))focus();else review();
        LinearLayout nav=row();nav.setBackgroundColor(Color.WHITE);
        for(String s:new String[]{"日程","周历","专注","复盘"}){Button b=button(s,()->show(s));b.setTextColor(page.equals(s)?GREEN:INK);nav.addView(b,new LinearLayout.LayoutParams(0,dp(58),1));}
        root.addView(nav);
    }
    private ArrayList<JSONObject> records(LocalDate d,boolean scheduled){
        ArrayList<JSONObject> list=new ArrayList<>();
        for(int i=0;i<events.length();i++){JSONObject e=events.optJSONObject(i);if(e!=null&&d.toString().equals(e.optString("day"))&&(e.optString("start").length()>0)==scheduled)list.add(e);}
        list.sort(Comparator.comparing(o->o.optString("start")));return list;
    }
    private String label(JSONObject e){return e.optString("title")+"  ·  "+e.optString("status","未完成");}
    private int catColor(String c){if(c.equals("学习")||c.equals("工作"))return BLUE;if(c.equals("运动")||c.equals("生活"))return GREEN;if(c.equals("休闲"))return GOLD;return PURPLE;}
    private void daily(){
        LinearLayout picker=row();picker.addView(button("‹ 前一天",()->{day=day.minusDays(1);show("日程");}),new LinearLayout.LayoutParams(0,-2,1));
        TextView date=text(day.format(DateTimeFormatter.ofPattern("MM月dd日 E",Locale.CHINA)),15,true);date.setGravity(Gravity.CENTER);picker.addView(date,new LinearLayout.LayoutParams(0,-2,2));
        picker.addView(button("后一天 ›",()->{day=day.plusDays(1);show("日程");}),new LinearLayout.LayoutParams(0,-2,1));body.addView(picker);gap(body,12);
        heading("待安排事项");
        ArrayList<JSONObject> waiting=records(day,false);
        if(waiting.size()==0)body.addView(text("还没有待安排事项",13,false));
        for(JSONObject e:waiting)eventCard(e,false);
        body.addView(button("＋ 添加待办 / 日程",()->edit(null)));gap(body,20);
        heading("日程时间轴");
        ArrayList<JSONObject> timed=records(day,true);
        if(timed.isEmpty())body.addView(text("今天还没有安排时间块",13,false));
        int hourStart=7,hourEnd=23;
        for(int h=hourStart;h<hourEnd;h++){
            LinearLayout line=row();TextView time=text(String.format(Locale.CHINA,"%02d:00",h),12,false);time.setTextColor(Color.GRAY);line.addView(time,new LinearLayout.LayoutParams(dp(53),-2));
            LinearLayout lane=column();lane.setPadding(dp(5),dp(4),0,dp(5));boolean found=false;
            for(JSONObject e:timed){int minute=toMinutes(e.optString("start"));if(minute/60==h){found=true;LinearLayout card=column();card.setBackground(bg(catColor(e.optString("category","学习")) & 0x00FFFFFF | 0x33000000,8)); // replace with soft background
                card.setBackground(bg(Color.rgb(235,242,240),8));pad(card,10);
                card.addView(text(e.optString("start")+"–"+e.optString("end")+"  "+e.optString("title"),14,true));
                TextView meta=text(e.optString("category")+" · "+e.optString("status","未完成"),12,false);meta.setTextColor(catColor(e.optString("category")));card.addView(meta);card.setOnClickListener(v->edit(e));
                lane.addView(card);gap(lane,4);
            }}
            if(!found){View divider=new View(this);divider.setBackgroundColor(Color.rgb(233,237,235));lane.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));}
            line.addView(lane,new LinearLayout.LayoutParams(0,-2,1));body.addView(line);gap(body,2);
        }
    }
    private int toMinutes(String s){try{String[] p=s.split(":");return Integer.parseInt(p[0])*60+Integer.parseInt(p[1]);}catch(Exception e){return 0;}}
    private void eventCard(JSONObject e,boolean calendar){LinearLayout r=row();r.setBackground(bg(Color.rgb(239,244,241),10));pad(r,10);TextView t=text(label(e),14,false);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));r.addView(button("编辑 ›",()->edit(e)));body.addView(r);gap(body,6);}
    private EditText field(String hint,String value){EditText e=new EditText(this);e.setText(value);e.setHint(hint);e.setSingleLine(true);e.setTextSize(15);return e;}
    private void edit(JSONObject old){
        LinearLayout box=column();pad(box,14);
        EditText title=field("事项名称",old==null?"":old.optString("title"));box.addView(title);
        EditText start=field("开始时间 HH:mm（可留空）",old==null?"":old.optString("start"));box.addView(start);
        EditText end=field("结束时间 HH:mm（可留空）",old==null?"":old.optString("end"));box.addView(end);
        Spinner category=new Spinner(this);ArrayAdapter<String> catAdapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,cats);category.setAdapter(catAdapter);category.setSelection(Math.max(0,Arrays.asList(cats).indexOf(old==null?"生活":old.optString("category","生活"))));box.addView(category);
        Spinner state=new Spinner(this);state.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,statuses));state.setSelection(Math.max(0,Arrays.asList(statuses).indexOf(old==null?"未完成":old.optString("status","未完成"))));box.addView(state);
        EditText note=field("备注 / 体验（可选）",old==null?"":old.optString("note"));box.addView(note);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(old==null?"添加事项":"编辑事项").setView(box).setNegativeButton("取消",null).setPositiveButton("保存",null);
        if(old!=null)dialog.setNeutralButton("删除",(d,w)->{remove(old);save();show("日程");});
        AlertDialog a=dialog.create();a.setOnShowListener(v->a.getButton(-1).setOnClickListener(b->{
            String name=title.getText().toString().trim(),s=start.getText().toString().trim(),en=end.getText().toString().trim();
            if(name.isEmpty()){title.setError("请填写事项名称");return;}
            if(!s.isEmpty()||!en.isEmpty()){if(!s.matches("([01]\\d|2[0-3]):[0-5]\\d")||!en.matches("([01]\\d|2[0-3]):[0-5]\\d")||toMinutes(en)<=toMinutes(s)){start.setError("请填写有效时间，如 09:00–10:00");return;}}
            JSONObject obj=old==null?new JSONObject():old;
            try{obj.put("id",old==null?UUID.randomUUID().toString():old.optString("id"));obj.put("day",day.toString());obj.put("title",name);obj.put("start",s);obj.put("end",en);obj.put("category",category.getSelectedItem().toString());obj.put("status",state.getSelectedItem().toString());obj.put("note",note.getText().toString());if(old==null)events.put(obj);save();}catch(Exception ignored){}
            a.dismiss();show("日程");
        }));a.show();
    }
    private void remove(JSONObject obj){JSONArray next=new JSONArray();for(int i=0;i<events.length();i++)if(events.optJSONObject(i)!=obj)next.put(events.optJSONObject(i));events=next;}
    private void weekly(){
        LocalDate monday=day.minusDays(day.getDayOfWeek().getValue()-1);
        heading(monday+" 至 "+monday.plusDays(6));
        LinearLayout controls=row();controls.addView(button("‹ 上周",()->{day=day.minusWeeks(1);show("周历");}));controls.addView(button("本周",()->{day=LocalDate.now();show("周历");}));controls.addView(button("下周 ›",()->{day=day.plusWeeks(1);show("周历");}));body.addView(controls);
        ScrollView sc=new ScrollView(this);HorizontalScrollView horizontal=new HorizontalScrollView(this);LinearLayout table=row();
        for(int d=0;d<7;d++){LocalDate date=monday.plusDays(d);LinearLayout col=column();col.setPadding(dp(2),dp(6),dp(2),0);TextView dayLabel=text(date.format(DateTimeFormatter.ofPattern("E dd",Locale.CHINA)),13,true);dayLabel.setGravity(Gravity.CENTER);col.addView(dayLabel);
            for(int h=7;h<23;h++){LinearLayout slot=column();slot.setBackground(bg(Color.rgb(247,248,247),4));ArrayList<JSONObject> todays=records(date,true);boolean added=false;
                for(JSONObject e:todays){if(toMinutes(e.optString("start"))/60==h){TextView tt=text(e.optString("title"),11,false);tt.setBackground(bg(catColor(e.optString("category")),5));tt.setTextColor(Color.WHITE);pad(tt,4);slot.addView(tt);added=true;}}
                if(!added){TextView placeholder=text(h+":00",9,false);placeholder.setTextColor(Color.LTGRAY);slot.addView(placeholder);}
                col.addView(slot,new LinearLayout.LayoutParams(dp(96),dp(53)));gap(col,3);
            }
            col.setOnClickListener(v->{day=date;show("日程");});table.addView(col);
        }
        horizontal.addView(table);body.addView(horizontal);gap(body,12);
        body.addView(text("左右滑动查看七天；点击任意一列进入当天日程。",12,false));
    }
    private void focus(){
        heading("连续思考训练");
        TextView clock=text("20:00",46,true);clock.setGravity(Gravity.CENTER);body.addView(clock);
        TextView hint=text("从一次短短的专注开始，遇到难题先独立思考。",14,false);hint.setGravity(Gravity.CENTER);body.addView(hint);
        body.addView(button("开始 / 重新开始 20 分钟",()->{focusUntil=SystemClock.elapsedRealtime()+20*60*1000L;delaying=false;tick(clock);}));
        body.addView(button("想刷手机？先延迟 5 分钟",()->{focusUntil=SystemClock.elapsedRealtime()+5*60*1000L;delaying=true;tick(clock);}));
        body.addView(button("停止计时",()->{focusUntil=0;clock.setText("20:00");}));gap(body,20);
        body.addView(text("小提示：本版计时需要保持 App 运行；后台提醒将在后续版本实现。",13,false));
    }
    private void tick(TextView clock){handler.post(new Runnable(){public void run(){if(focusUntil==0)return;long diff=Math.max(0,focusUntil-SystemClock.elapsedRealtime());clock.setText(String.format(Locale.CHINA,"%02d:%02d",diff/60000,(diff/1000)%60));if(diff>0&&clock.isAttachedToWindow())handler.postDelayed(this,1000);else if(diff==0){focusUntil=0;new AlertDialog.Builder(MainActivity.this).setMessage(delaying?"你完成了一次延迟满足练习！":"本次专注结束！").setPositiveButton("好",null).show();}}});}
    private void review(){
        heading("每日生活复盘");body.addView(text(day.toString(),14,false));gap(body,8);
        JSONObject data=reviews.optJSONObject(day.toString());if(data==null)data=new JSONObject();
        TextView score=text("今日幸福感："+data.optInt("mood",3)+"/5",16,true);body.addView(score);
        SeekBar bar=new SeekBar(this);bar.setMax(4);bar.setProgress(data.optInt("mood",3)-1);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){score.setText("今日幸福感："+(p+1)+"/5");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});body.addView(bar);
        TextView q=text("今天有哪些让你感到快乐的瞬间？",15,true);body.addView(q);
        EditText joy=field("可以只是一些小事",data.optString("joy"));joy.setSingleLine(false);joy.setMinLines(3);body.addView(joy);gap(body,12);
        body.addView(text("休闲体验 / 今天的感受",15,true));EditText note=field("没有标准答案",data.optString("note"));note.setSingleLine(false);note.setMinLines(4);body.addView(note);
        body.addView(button("保存今日复盘",()->{try{JSONObject a=new JSONObject();a.put("mood",bar.getProgress()+1);a.put("joy",joy.getText().toString());a.put("note",note.getText().toString());reviews.put(day.toString(),a);save();Toast.makeText(this,"已保存在手机中",Toast.LENGTH_SHORT).show();}catch(Exception ignored){}}));
        gap(body,20);heading("最近 7 天幸福感");for(int i=6;i>=0;i--){LocalDate d=LocalDate.now().minusDays(i);JSONObject r=reviews.optJSONObject(d.toString());int m=r==null?0:r.optInt("mood");LinearLayout line=row();line.addView(text(d.format(DateTimeFormatter.ofPattern("MM/dd"))+"  ",12,false));ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(5);progress.setProgress(m);line.addView(progress,new LinearLayout.LayoutParams(0,dp(16),1));line.addView(text("  "+(m==0?"—":m+"/5"),12,false));body.addView(line);gap(body,8);}
    }
}
