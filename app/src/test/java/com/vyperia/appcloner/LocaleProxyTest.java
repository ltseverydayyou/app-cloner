package com.vyperia.appcloner;

import org.junit.Test;
import top.niunaijun.blackbox.fake.service.ILocaleManagerProxy;
import static org.junit.Assert.*;

public class LocaleProxyTest {
    @Test public void guestSelfQueryUsesTheRealHostAndRealAndroidUser() {
        Object[] original={"com.mm.android.DMSS",7};
        Object[] sent=ILocaleManagerProxy.queryArgs("getApplicationLocales",original,"com.mm.android.DMSS","com.vyperia.appcloner",0);
        assertArrayEquals(new Object[]{"com.vyperia.appcloner",0},sent);
        assertArrayEquals(new Object[]{"com.mm.android.DMSS",7},original);
        assertNotSame(original,sent);
    }
    @Test public void anotherAppsLocaleQueryIsNotRewritten() {
        Object[] args={"com.example.other",0};
        assertSame(args,ILocaleManagerProxy.queryArgs("getApplicationLocales",args,"com.mm.android.DMSS","com.vyperia.appcloner",0));
    }
    @Test public void localeWritesDoNotChangeTheHostsLanguage() {
        Object[] args={"com.mm.android.DMSS",0,null,false};
        assertSame(args,ILocaleManagerProxy.queryArgs("setApplicationLocales",args,"com.mm.android.DMSS","com.vyperia.appcloner",0));
    }
    @Test public void unknownCallsAndArgumentsPassThrough() {
        assertNull(ILocaleManagerProxy.queryArgs("getSystemLocales",null,"guest","host",0));
        Object[] args={"guest"};
        assertSame(args,ILocaleManagerProxy.queryArgs("getApplicationLocales",args,"guest","host",0));
        Object[] none={"guest",0};
        assertSame(none,ILocaleManagerProxy.queryArgs("getApplicationLocales",none,null,"host",0));
    }
}
