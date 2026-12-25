package tw.ichewx;

import java.util.*;

/** Pure GUI-pixel geometry shared by rendering, hit testing and regression tests. */
public final class OverlayGeometry {
    public record Rect(int x,int y,int width,int height) {
        public int right(){return x+width;}
        public int bottom(){return y+height;}
        public boolean contains(double px,double py){return px>=x&&px<right()&&py>=y&&py<bottom();}
        public boolean overlaps(Rect other){return x<other.right()&&right()>other.x&&y<other.bottom()&&bottom()>other.y;}
    }
    public record Item(Rect cell,Rect keycap,int index,boolean wrapped) {}
    public record Layout(Rect panel,Rect header,List<Item> items,int pageSize,int pageStart,boolean vertical,int textWidth) {}
    private OverlayGeometry() {}

    public static Layout layout(int screenWidth,int screenHeight,int anchorX,int anchorY,Rect target,
                                int wantedPage,int gap,boolean preferredVertical,boolean preferBelow,
                                int lineHeight,int headerWidth,List<Integer> textWidths,int selected) {
        int gutter=3,padding=4,key=12,textGap=4;
        int usableWidth=Math.max(48,screenWidth-gutter*2);
        int maxText=textWidths.stream().mapToInt(Integer::intValue).max().orElse(0);
        int naturalCell=key+textGap+maxText+gap;
        boolean vertical=preferredVertical;
        int page=Math.max(1,Math.min(9,wantedPage));
        if(!vertical && naturalCell*page+padding*2>usableWidth) {
            page=Math.max(1,usableWidth/Math.max(1,naturalCell));
            if(page<2 && textWidths.size()>1) vertical=true;
        }
        int targetTop=Math.clamp(target==null?anchorY:target.y,gutter,Math.max(gutter,screenHeight-gutter));
        int targetBottom=Math.clamp(target==null?anchorY+lineHeight:target.bottom(),gutter,Math.max(gutter,screenHeight-gutter));
        int roomAbove=Math.max(0,targetTop-gutter);
        int roomBelow=Math.max(0,screenHeight-targetBottom-gutter);
        int maxRows=Math.max(1,(Math.max(roomAbove,roomBelow)-lineHeight-padding*2)/lineHeight);
        if(vertical) page=Math.min(page,maxRows);
        int start=Math.min(Math.max(0,selected/page*page),Math.max(0,textWidths.size()-1));
        start=start/page*page;
        int end=Math.min(textWidths.size(),start+page);
        int count=Math.max(1,end-start);
        int candidateWidth=Math.min(usableWidth-padding*2,key+textGap+maxText+gap);
        int panelWidth=Math.min(usableWidth,vertical?Math.max(headerWidth+padding*2,candidateWidth+padding*2)
            :Math.max(headerWidth+padding*2,Math.min(usableWidth,naturalCell*count+padding*2)));
        int wrapWidth=Math.max(12,panelWidth-padding*2-key-textGap-gap);
        boolean wrapped=maxText>wrapWidth;
        int candidateLines=wrapped?Math.max(1,(maxText+wrapWidth-1)/wrapWidth):1;
        if(!vertical&&wrapped){vertical=true;page=1;start=Math.min(selected,Math.max(0,textWidths.size()-1));end=Math.min(textWidths.size(),start+1);count=1;}
        int rowHeight=lineHeight*candidateLines;
        int bodyHeight=vertical?rowHeight*count:rowHeight;
        int panelHeight=padding+lineHeight+bodyHeight+padding;
        int baseX=Math.clamp(anchorX-padding,gutter,Math.max(gutter,screenWidth-panelWidth-gutter));
        int above=targetTop-panelHeight-3;
        int below=targetBottom+3;
        boolean placeBelow=preferBelow?below+panelHeight<=screenHeight-gutter:above<gutter&&below+panelHeight<=screenHeight-gutter;
        int baseY=Math.clamp(placeBelow?below:above,gutter,Math.max(gutter,screenHeight-panelHeight-gutter));
        Rect panel=new Rect(baseX,baseY,panelWidth,panelHeight);
        Rect header=new Rect(baseX+padding,baseY+padding,panelWidth-padding*2,lineHeight);
        List<Item> items=new ArrayList<>();
        int bodyY=header.bottom();
        int horizontalWidth=Math.max(1,(panelWidth-padding*2)/count);
        for(int i=start;i<end;i++) {
            int offset=i-start;
            int x=baseX+padding+(vertical?0:offset*horizontalWidth);
            int y=bodyY+(vertical?offset*rowHeight:0);
            int width=vertical?panelWidth-padding*2:(offset==count-1?panel.right()-padding-x:horizontalWidth);
            Rect cell=new Rect(x,y,width,rowHeight);
            Rect cap=new Rect(x,y+(rowHeight-key)/2,key,key);
            items.add(new Item(cell,cap,i,wrapped));
        }
        return new Layout(panel,header,List.copyOf(items),page,start,vertical,wrapWidth);
    }
}
