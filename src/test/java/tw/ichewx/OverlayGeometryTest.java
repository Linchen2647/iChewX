package tw.ichewx;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OverlayGeometryTest {
    private static final OverlayGeometry.Rect TARGET=new OverlayGeometry.Rect(5,430,840,18);
    private static OverlayGeometry.Layout layout(int w,int h,int x,int y,int page,boolean vertical,List<Integer> widths,int selected){
        return OverlayGeometry.layout(w,h,x,y,TARGET,page,6,vertical,false,14,92,widths,selected);
    }
    @Test void clampsAllEdges(){
        for(int[] point:new int[][]{{-200,-100},{0,0},{853,479},{2000,2000}}){
            var p=layout(854,480,point[0],point[1],3,false,List.of(40,44,48),0).panel();
            assertTrue(p.x()>=3&&p.y()>=3);assertTrue(p.right()<=851&&p.bottom()<=477,p.toString());
        }
    }
    @Test void flipsAboveChat(){
        var l=layout(854,480,8,448,3,false,List.of(60,60,60),0);
        assertTrue(l.panel().bottom()<=TARGET.y());assertFalse(l.panel().overlaps(TARGET));
    }
    @Test void narrowFallsBackVertical(){
        var l=layout(100,80,8,60,9,false,List.of(120,80,100),1);
        assertTrue(l.vertical());assertTrue(l.pageSize()>=1);assertTrue(l.panel().right()<=97);
    }
    @Test void hitboxesAreDistinctAndInsidePanel(){
        var l=layout(854,480,20,430,3,false,List.of(50,55,60),1);
        Set<OverlayGeometry.Rect> cells=new HashSet<>();
        for(var item:l.items()){
            assertTrue(cells.add(item.cell()));assertTrue(l.panel().contains(item.cell().x(),item.cell().y()));
            assertTrue(item.cell().contains(item.keycap().x(),item.keycap().y()));
            assertEquals(item.index(),l.items().stream().filter(i->i.cell().contains(item.cell().x()+1,item.cell().y()+1)).findFirst().orElseThrow().index());
        }
    }
    @Test void pageTracksSelected(){
        var l=layout(854,480,20,430,3,false,Collections.nCopies(9,50),7);
        assertEquals(6,l.pageStart());assertEquals(List.of(6,7,8),l.items().stream().map(OverlayGeometry.Item::index).toList());
    }
    @Test void scaleUsesGuiPixels(){
        var one=layout(854,480,100,430,3,false,List.of(60,60),0);
        var two=layout(427,240,50,215,3,false,List.of(60,60),0);
        assertTrue(one.panel().right()<=851);assertTrue(two.panel().right()<=424);
    }
    @Test void longTextWrapsWithoutDroppingIdentity(){
        var l=layout(140,100,10,70,3,false,List.of(300,290),0);
        assertTrue(l.vertical());assertTrue(l.items().getFirst().wrapped());assertEquals(0,l.items().getFirst().index());
    }
    @Test void verticalPageRespectsHeight(){
        var l=layout(240,90,12,70,9,true,Collections.nCopies(9,40),0);
        assertTrue(l.vertical());assertTrue(l.pageSize()<9);assertTrue(l.panel().bottom()<=87);
    }
}
