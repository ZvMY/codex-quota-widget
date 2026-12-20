package local.yuqi.quota;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;

final class Percent {
    private static final int FLAGS=Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;

    static CharSequence format(String value){
        return styled(value, null);
    }

    static CharSequence mini(String value, Palette palette){
        return styled(value, palette);
    }

    // Only framework spans can travel to the launcher through RemoteViews.
    private static CharSequence styled(String value, Palette mini){
        if(!value.endsWith("%") || value.length()<2)return value;
        SpannableString text=new SpannableString(value);
        int unit=value.length()-1;
        if(mini!=null){
            text.setSpan(new TypefaceSpan("sans-serif-medium"),0,unit,FLAGS);
            int tint=mini.name.equals("Lagoon")?0xffd4f4f6:mini.detail;
            text.setSpan(new ForegroundColorSpan(tint),unit,value.length(),FLAGS);
        }
        text.setSpan(new RelativeSizeSpan((mini==null?13f:12f)/19f),unit,value.length(),FLAGS);
        return text;
    }
}
