package il.co.londkirs.coinpocket;

import android.app.Activity;
import android.os.Bundle;

public class ShortcutTap extends Activity {
    public void onCreate(Bundle state){super.onCreate(state);if(state==null) Actions.collect(this,"קיצור דרך");finish();}
}
