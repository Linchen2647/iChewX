package tw.ichewx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.client.gui.screen.world.*;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.util.StringHelper;
import tw.ichewx.api.TextInputAdapter;
import tw.ichewx.mixin.*;

final class Editors {
    static TextInputAdapter find(Screen s,Options o) {
        if(s==null || s instanceof Settings || o.safe || !o.enabled || o.mode.equals("system")) return null;
        if(s instanceof ChatScreen && !o.chat) return null;
        if(o.signs && s instanceof SignAccess sign && sign.ichewx$selection()!=null)
            return new Sign(s,sign,sign.ichewx$selection());
        if(o.signs && s instanceof BookEditScreen && s.getFocused() instanceof EditBoxWidget w && w.isFocused())
            return new Book(w,((BookAccess)w).ichewx$box());
        boolean allowed=s instanceof ChatScreen || o.anvil && s instanceof AnvilScreen || o.creative && s instanceof CreativeInventoryScreen ||
            o.names && (s instanceof CreateWorldScreen || s instanceof EditWorldScreen || s instanceof SelectWorldScreen ||
                s instanceof ServerAccess server && server.ichewx$name()==s.getFocused());
        if(allowed) {
            if(s.getFocused() instanceof TextFieldWidget w && w.isActive()) return new Field(w,(FieldAccess)w);
            if(s instanceof CreativeInventoryScreen || s instanceof AnvilScreen)
                for(var child:s.children()) if(child instanceof TextFieldWidget w && w.isActive()) return new Field(w,(FieldAccess)w);
            return null;
        }
        return TextInputAdapter.find(s);
    }
    static String expected(TextInputAdapter t,String value) {
        return t.text().substring(0,Math.min(t.cursor(),t.end()))+value+t.text().substring(Math.max(t.cursor(),t.end()));
    }
    public record Field(TextFieldWidget widget,FieldAccess a) implements TextInputAdapter {
        public Object identity(){return widget;}
        public String text(){return widget.getText();}
        public int cursor(){return widget.getCursor();}
        public int end(){return a.ichewx$end();}
        public int limit(){return a.ichewx$max();}
        public int x(){return a.ichewx$x()+MinecraftClient.getInstance().textRenderer.getWidth(text().substring(Math.min(a.ichewx$first(),cursor()),cursor()));}
        public int y(){return a.ichewx$y();}
        public boolean replace(String value) {
            String next=expected(this,value);
            if(!StringHelper.stripInvalidChars(value).equals(value) || next.length()>limit() || !a.ichewx$accept().test(next)) return false;
            widget.write(value);
            return text().equals(next);
        }
    }
    record Sign(Screen screen,SignAccess a,SelectionManager manager) implements TextInputAdapter {
        public Object identity(){return manager;}
        public String text(){return a.ichewx$messages()[a.ichewx$row()];}
        public int cursor(){return manager.getSelectionStart();}
        public int end(){return manager.getSelectionEnd();}
        public int limit(){return 384;}
        public int x(){return screen.width/2-MinecraftClient.getInstance().textRenderer.getWidth(text())/2;}
        public int y(){return screen.height/2-24+a.ichewx$row()*10;}
        public boolean replace(String value){String next=expected(this,value); manager.insert(value); return text().equals(next);}
    }
    record Book(EditBoxWidget widget,EditBox box) implements TextInputAdapter {
        public Object identity(){return box;}
        public String text(){return box.getText();}
        public int cursor(){return box.getCursor();}
        public int end(){return ((EditAccess)box).ichewx$end();}
        public int limit(){return box.hasMaxLength()?box.getMaxLength():Integer.MAX_VALUE;}
        public int x(){return widget.getX();}
        public int y(){return widget.getY()+box.getCurrentLineIndex()*9-(int)widget.getScrollY();}
        public boolean replace(String value){
            String next=expected(this,value); if(next.length()>limit()) return false;
            box.replaceSelection(value); return text().equals(next);
        }
    }
}
