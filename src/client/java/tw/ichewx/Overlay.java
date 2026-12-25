package tw.ichewx;

import java.util.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** One renderer and one geometry model for live editors and Settings preview. */
final class Overlay {
    private static final int BORDER=0xff454b54, TEXT=0xfff2f4f7, SECONDARY=0xffaab2bd;
    private OverlayGeometry.Layout layout;
    private List<String> rows=List.of(),measuredCandidates=List.of();
    private List<Integer> measuredWidths=List.of();
    private TextRenderer measuredFont;
    private int fixedBadgeWidth=-1;
    private float zoom=1;
    private String previousStatus="";
    private long statusSince,pressedUntil;
    private int pressed=-1;
    int pageSize=3;

    void invalidate(){layout=null;rows=measuredCandidates=List.of();measuredWidths=List.of();measuredFont=null;fixedBadgeWidth=-1;}
    int hit(double x,double y){
        if(layout==null)return -1;
        double px=x/zoom,py=y/zoom;
        for(var item:layout.items())if(item.cell().contains(px,py))return item.index();
        return -1;
    }
    void press(int index,long now){pressed=index;pressedUntil=now+110_000_000L;}
    private static String badge(String status,long now,Options o){
        String value=Text.translatable("ichewx."+status).getString();
        if(status.equals("waiting")&&o.animations&&!o.reduceMotion){
            int dots=(int)((now/300_000_000L)%4);
            value+=switch(dots){case 1->" ·  ";case 2->" ·· ";case 3->" ···";default->"    ";};
        }
        return value;
    }
    private static int blend(int from,int to,float amount){
        int a=(int)(((from>>>24)&255)*(1-amount)+((to>>>24)&255)*amount);
        int r=(int)(((from>>>16)&255)*(1-amount)+((to>>>16)&255)*amount);
        int g=(int)(((from>>>8)&255)*(1-amount)+((to>>>8)&255)*amount);
        int b=(int)((from&255)*(1-amount)+(to&255)*amount);
        return a<<24|r<<16|g<<8|b;
    }
    void draw(DrawContext g,TextRenderer f,int width,int height,int cx,int cy,OverlayGeometry.Rect target,
              int mouseX,int mouseY,String raw,int cursor,String status,List<String> candidates,int selected,
              boolean choosing,Options o,long now){
        if(candidates==null)candidates=List.of();
        g.createNewRootLayer();
        zoom=o.scale/100f;
        int sw=Math.max(48,(int)(width/zoom)),sh=Math.max(32,(int)(height/zoom));
        int ax=(int)(cx/zoom),ay=(int)(cy/zoom);
        OverlayGeometry.Rect scaledTarget=target==null?null:new OverlayGeometry.Rect(
            (int)(target.x()/zoom),(int)(target.y()/zoom),Math.max(1,(int)(target.width()/zoom)),Math.max(1,(int)(target.height()/zoom)));
        int line=f.fontHeight+5;
        if(measuredFont!=f || !measuredCandidates.equals(candidates)) {
            var widths=new ArrayList<Integer>(candidates.size());
            for(String candidate:candidates)widths.add(f.getWidth(candidate));
            measuredCandidates=List.copyOf(candidates);measuredWidths=List.copyOf(widths);measuredFont=f;
        }
        if(fixedBadgeWidth<0) {
            fixedBadgeWidth=24;
            for(String key:List.of("local","waiting","reserved","ai","timeoutError"))
                fixedBadgeWidth=Math.max(fixedBadgeWidth,f.getWidth(Text.translatable("ichewx."+key).getString()+(key.equals("waiting")?" ···":"")));
        }
        int headerWidth=fixedBadgeWidth+8+Math.min(f.getWidth(raw),Math.max(20,sw/2))+f.getWidth(" 99/99")+10;
        layout=OverlayGeometry.layout(sw,sh,ax,ay,scaledTarget,o.page,o.gap,o.vertical,o.below,line,headerWidth,measuredWidths,selected);
        rows=List.copyOf(candidates);pageSize=layout.pageSize();
        if(!status.equals(previousStatus)){previousStatus=status;statusSince=now;}
        int hover=hit(mouseX,mouseY);
        var m=g.getMatrices();m.pushMatrix();m.scale(zoom,zoom);
        var panel=layout.panel();
        int background=(o.opacity*255/100<<24)|(o.theme.equals("vanilla")?0x101010:0x171a1f);
        g.fill(panel.x()-1,panel.y()-1,panel.right()+1,panel.bottom()+1,BORDER);
        g.fill(panel.x(),panel.y(),panel.right(),panel.bottom(),background);
        int accent=o.accent();
        int stateColor=switch(status){case "waiting"->0xffc9a8ef;case "reserved"->0xffffd670;case "ai","learned"->accent;case "local","choose"->TEXT;default->0xffff918a;};
        if(status.equals("reserved")&&o.animations&&!o.reduceMotion&&now-statusSince<240_000_000L)stateColor=blend(stateColor,TEXT,.28f);
        if(status.equals("ai")&&o.animations&&!o.reduceMotion&&now-statusSince<180_000_000L)accent=blend(BORDER,accent,(now-statusSince)/180_000_000f);
        var header=layout.header();
        String state=badge(status,now,o);
        g.drawText(f,state,header.x(),header.y()+2,stateColor,false);
        int stateWidth=fixedBadgeWidth+8;
        int page=(layout.pageStart()/Math.max(1,pageSize))+1;
        int pages=Math.max(1,(candidates.size()+Math.max(1,pageSize)-1)/Math.max(1,pageSize));
        String pageText=candidates.isEmpty()?"":page+"/"+pages;
        int pageX=header.right()-f.getWidth(pageText);
        int composeX=header.x()+stateWidth;
        int composeMax=Math.max(8,pageX-composeX-5);
        String before=f.trimToWidth(raw.substring(0,Math.clamp(cursor,0,raw.length())),composeMax,true);
        String compose=before+f.trimToWidth(raw.substring(Math.clamp(cursor,0,raw.length())),Math.max(0,composeMax-f.getWidth(before)));
        g.drawText(f,compose,composeX,header.y()+2,TEXT,false);
        int caret=composeX+f.getWidth(before);
        g.fill(composeX,header.bottom()-2,Math.min(pageX-3,composeX+f.getWidth(compose)),header.bottom()-1,accent);
        g.fill(caret,header.y()+1,caret+1,header.bottom()-2,accent);
        g.drawText(f,pageText,pageX,header.y()+2,SECONDARY,false);
        for(var item:layout.items()){
            int i=item.index();var cell=item.cell();var cap=item.keycap();
            boolean active=i==selected,over=i==hover,down=i==pressed&&now<pressedUntil;
            int fill=active?accent:over?blend(background,accent,.24f):0;
            if(fill!=0)g.fill(cell.x(),cell.y(),cell.right(),cell.bottom(),down?blend(fill,0xffffffff,.18f):fill);
            int capFill=active?0xff284b43:over?0xff3f4b51:0xff30373e;
            g.fill(cap.x(),cap.y(),cap.right(),cap.bottom(),capFill);
            String number=Integer.toString(i-layout.pageStart()+1);
            g.drawText(f,number,cap.x()+(cap.width()-f.getWidth(number))/2,cap.y()+(cap.height()-f.fontHeight)/2,active?TEXT:SECONDARY,false);
            int ink=active?0xff13231f:over?TEXT:0xffe7eaee;
            String text=rows.get(i);int tx=cap.right()+4;
            if(item.wrapped()){
                int y=cell.y();String rest=text;
                while(!rest.isEmpty()&&y+f.fontHeight<=cell.bottom()){
                    String part=f.trimToWidth(rest,layout.textWidth());if(part.isEmpty())break;
                    g.drawText(f,part,tx,y+(line-f.fontHeight)/2,ink,false);rest=rest.substring(part.length());y+=line;
                }
            }else g.drawText(f,text,tx,cell.y()+(cell.height()-f.fontHeight)/2,ink,false);
        }
        m.popMatrix();
    }
}
