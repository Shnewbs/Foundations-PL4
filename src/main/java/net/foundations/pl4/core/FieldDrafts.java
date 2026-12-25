package net.foundations.pl4.core;

import java.util.HashMap;
import java.util.Map;

/** Keeps text a player typed but has not applied when a screen rebuilds its fields. */
public final class FieldDrafts {
    private final Map<String,String> saved=new HashMap<>(),typed=new HashMap<>();
    /** Call before the old fields are dropped. */
    public void capture(String key,String text){if(text.equals(saved.get(key)))typed.remove(key);else typed.put(key,text);}
    /** Text for a rebuilt field: the draft if there is one, otherwise the saved value. */
    public String show(String key,String value){saved.put(key,value);return typed.getOrDefault(key,value);}
    /** The field now belongs to something else, so its draft no longer applies. */
    public void forget(String key){typed.remove(key);}
}
