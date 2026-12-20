package local.yuqi.quota;
import android.content.Context;
final class Words extends Copy {
    private Words(boolean chinese){super(chinese);}
    static Words read(Context c){
        return new Words(c.getSharedPreferences("appearance",0).getBoolean("zh",false));
    }
    static Words toggle(Context c){
        boolean chinese=!read(c).zh;
        c.getSharedPreferences("appearance",0).edit().putBoolean("zh",chinese).apply();
        return new Words(chinese);
    }
}
