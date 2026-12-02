package top.mirv.ican;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import android.view.View;
final public class EntryActivity extends Activity {
    EditText field(LinearLayout l,String hint,boolean numeric){
        TextView caption=new TextView(this);caption.setText(hint);caption.setTextSize(15);caption.setTextColor(Meds.prefs(this).getString("theme","light").equals("dark")?0xffedf5f2:0xff172c2b);caption.setTypeface(null,android.graphics.Typeface.BOLD);
        caption.setPadding(0,(int)(8*getResources().getDisplayMetrics().density),0,0);l.addView(caption);
        EditText e=new EditText(this);e.setId(View.generateViewId());caption.setLabelFor(e.getId());e.setSingleLine(true);e.setTextSize(17);
        if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);l.addView(e);return e;
    }
    double number(EditText e,double min,double max){double x=Double.parseDouble(e.getText().toString().trim().replace(',','.'));if(!Double.isFinite(x)||x<min||x>max)throw new IllegalArgumentException();return x;}
    @Override public void onCreate(Bundle b){if(Meds.prefs(this).getString("theme","light").equals("dark"))setTheme(android.R.style.Theme_Material_Dialog_NoActionBar);super.onCreate(b);
        String key=getIntent().getStringExtra("key");Actions.Item i=Actions.get(this,key);if(i==null||!i.enabled()||!i.input()){finish();return;}
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);int pad=(int)(20*getResources().getDisplayMetrics().density);l.setPadding(pad,0,pad,0);
        String kind=i.kind();EditText a=field(l,switch(kind){case "bp"->"Верхнее давление, мм рт. ст.";case "med"->"Название";case "glucose"->"Сахар, ммоль/л";case "weight"->"Вес, кг";case "pulse"->"Ударов в минуту";case "sleep"->"Часы сна";default->"Оценка 1–10";},!kind.equals("med"));
        EditText second=kind.equals("bp")?field(l,"Нижнее давление, мм рт. ст.",true):kind.equals("med")?field(l,"Фактически принятая доза",false):null;
        EditText third=kind.equals("bp")?field(l,"Пульс, уд/мин (необязательно)",true):null;
        ScrollView scroll=new ScrollView(this);scroll.addView(l);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(i.icon()+" "+i.name()).setView(scroll).setNegativeButton("Отмена",(di,w)->finish()).setPositiveButton("Записать",null).setOnCancelListener(di->finish()).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{
            Double x=null,y=null,z=null;String note="";
            if(kind.equals("med")){String name=a.getText().toString().trim(),dose=second.getText().toString().trim();if(name.isEmpty()||dose.isEmpty())throw new IllegalArgumentException();note=name+" — "+dose;}
            else if(kind.equals("bp")){x=number(a,1,400);y=number(second,1,400);if(x<y||x!=Math.rint(x)||y!=Math.rint(y))throw new IllegalArgumentException();if(!third.getText().toString().trim().isEmpty()){z=number(third,1,350);if(z!=Math.rint(z))throw new IllegalArgumentException();}}
            else{x=number(a,switch(kind){case "glucose","weight","sleep"->0.1;default->1;},switch(kind){case "glucose"->100;case "weight"->1000;case "pulse"->350;case "sleep"->24;default->10;});if(kind.equals("pulse")&&x!=Math.rint(x))throw new IllegalArgumentException();}
            try(Store s=new Store(this)){s.add(kind,x,y,z,note);}Quick.refresh(this);d.dismiss();finish();
        }catch(IllegalArgumentException ex){Toast.makeText(this,"Проверьте значения",Toast.LENGTH_SHORT).show();}}));d.show();
    }
}
