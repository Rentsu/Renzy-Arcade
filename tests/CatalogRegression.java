package com.renzy.arcade;
import java.util.Arrays;
public final class CatalogRegression {
    private static int checks;
    private static void check(boolean ok) {
        checks++;
        if (!ok)throw new AssertionError("catalog check "+checks);
    }
    public static void main(String[] args){
        check(ArcadeCatalog.ART.length==GameHistory.NAMES.length);
        check(ArcadeCatalog.CATEGORY.length==GameHistory.NAMES.length);
        check(ArcadeCatalog.DETAIL.length==GameHistory.NAMES.length);
        check(ArcadeCatalog.filter("","All").length==10);
        check(Arrays.equals(ArcadeCatalog.filter("  tOwEr  ","All"),new int[]{9}));
        check(ArcadeCatalog.filter("Rush","Action").length==2);
        check(ArcadeCatalog.filter("rush","Cards").length==0);
        check(ArcadeCatalog.filter("","Cards").length==1);
        check(ArcadeCatalog.filter("","Puzzle").length==3);
        check(ArcadeCatalog.filter("","Strategy").length==4);
        check(ArcadeCatalog.filter("nonsense","All").length==0);
        check(ArcadeCatalog.filter(null,"All").length==10);
        for(int width=240;width<=1400;width++){
            int expected=width>=900?4:width>=680?3:2;
            check(ArcadeCatalog.columns(width)==expected);
            check(ArcadeCatalog.homeLimit(width)==(width>=600?10:4));
        }
        System.out.println("PASS "+checks+" catalog and responsive breakpoint assertions");
    }
}
