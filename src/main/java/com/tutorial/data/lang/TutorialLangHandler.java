package com.tutorial.data.lang;

import com.mapleutillib.api.registry.ModLangProvider;

import static com.tutorial.MapleMCTutorial.REGISTRY;

public class TutorialLangHandler {

    public static void addLang(String key, String cn, String en) {
        REGISTRY.lang(key, en);
        REGISTRY.lang(ModLangProvider.LANG_ZH_CN, key, cn);
    }

    public static void init() {

        addLang("example.example.example", "示例", "Example");
    }
}
