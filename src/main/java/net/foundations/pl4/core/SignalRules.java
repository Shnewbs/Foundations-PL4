package net.foundations.pl4.core;

import java.util.*;
import java.util.function.Function;

/** Bounded, fail-closed automation rules; no Minecraft or provider dependencies. */
public final class SignalRules {
    public static final int MAX_STATEMENTS=16;
    public static final Set<String> OPERATORS=Set.of(">=",">","<","<=","=","!=");
    public record Statement(UUID id,String reader,String key,String operator,double threshold) {
        public Statement {
            Objects.requireNonNull(id);
            if(reader==null||key==null||reader.length()>64||key.length()>128||!OPERATORS.contains(operator)||!Double.isFinite(threshold)||Math.abs(threshold)>1e15)
                throw new IllegalArgumentException("Invalid statement");
        }
    }
    public static boolean compare(Double value,double threshold,String operator){
        if(value==null||!Double.isFinite(value)||!Double.isFinite(threshold))return false;
        return switch(operator){case ">="->value>=threshold;case ">"->value>threshold;case "<"->value<threshold;case "<="->value<=threshold;case "="->value==threshold;case "!="->value!=threshold;default->false;};
    }
    public static int signal(List<Statement> statements,boolean all,int strength,Function<Statement,Double> lookup){return signal(statements,all,false,strength,lookup);}
    /** whenFalse restores PL2's ONE_FALSE / ALL_FALSE. Missing data still never satisfies a condition. */
    public static int signal(List<Statement> statements,boolean all,boolean whenFalse,int strength,Function<Statement,Double> lookup){
        if(statements.isEmpty()||statements.size()>MAX_STATEMENTS)return 0;
        boolean result=all;
        for(Statement statement:statements){Double value=lookup.apply(statement);boolean pass=value!=null&&Double.isFinite(value)&&compare(value,statement.threshold(),statement.operator())!=whenFalse;if(all)result&=pass;else result|=pass;}
        return result?net.foundations.pl4.compat.PortMath.clamp(strength,0,15):0;
    }
    /** PL2 redstone receiver modes over its linked emitter networks: 0 any on, 1 any off, 2 all on, 3 all off. */
    public static boolean emitters(int mode,int links,List<Boolean> powered){
        if(powered.isEmpty()||mode>=2&&powered.size()<links)return false; // "All" needs every linked emitter online.
        return switch(mode){case 1->powered.contains(false);case 2->!powered.contains(false);case 3->!powered.contains(true);default->powered.contains(true);};
    }
    private SignalRules(){}
}
