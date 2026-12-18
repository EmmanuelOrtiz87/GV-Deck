package app.gentlevanguard.deck;

import java.util.ArrayList;
import java.util.Collections;

final class SequencePlan {
    enum Tool {
        COMMAND("command","Command Center"), AGENDA("agenda","GV Agenda"), MUSIC("music","Gentle Music");
        final String id, label;
        Tool(String id,String label){this.id=id;this.label=label;}
    }
    private final ArrayList<Tool> steps = new ArrayList<>();
    SequencePlan(String saved) {
        if(saved.isEmpty()) return;
        for(String id:saved.split(",",-1)){
            int before=size();
            for(Tool t:Tool.values()) if(t.id.equals(id)) add(t);
            if(size()==before){steps.clear();return;}
        }
    }
    int size(){return steps.size();}
    Tool get(int index){return steps.get(index);}
    boolean contains(Tool tool){return steps.contains(tool);}
    void add(Tool tool){if(!contains(tool)) steps.add(tool);}
    void remove(int index){steps.remove(index);}
    void up(int index){if(index>0) Collections.swap(steps,index,index-1);}
    String save(){
        String result="";
        for(Tool tool:steps) result+=(result.isEmpty()?"":",")+tool.id;
        return result;
    }

    enum Trigger {
        MANUAL(0), SHORT(10), LONG(30), MUTE(60);
        final int seconds;
        Trigger(int seconds){this.seconds=seconds;}
        static Trigger load(String key){
            for(Trigger trigger:values()) if(trigger.name().equals(key)) return trigger;
            return MANUAL;
        }
    }

    // A trigger can offer a preview, never send a command.
    interface Watch {
        boolean active();
        long now();
        boolean muted() throws Exception;
        void tick(int remaining) throws InterruptedException;
    }
    static boolean awaitPreview(Watch watch,Trigger trigger) throws Exception {
        long deadline=watch.now()+1000L*trigger.seconds;
        boolean audible=false;
        while(watch.active()){
            long left=deadline-watch.now();
            if(left<=0)return trigger!=Trigger.MUTE;
            if(trigger==Trigger.MUTE){
                boolean muted=watch.muted();
                if(!watch.active() || watch.now()>=deadline)return false;
                if(muted && audible)return true;
                audible=!muted;
            }
            watch.tick((int)((left+999)/1000));
        }
        return false;
    }

    interface Host {
        boolean active();
        String available(String id) throws Exception;
        boolean send(String id,String action) throws Exception;
        void waitForStartup() throws InterruptedException;
    }

    // Never repeat a write, including when the server response is lost.
    int run(Host host) throws Exception {return run(host,false);}
    int run(Host host,boolean onlyRunning) throws Exception {
        int done=0;
        for(Tool tool:steps){
            if(!host.active()) break;
            String action=host.available(tool.id);
            if(!onlyRunning && "start".equals(action) && tool!=Tool.COMMAND){
                if(!host.active() || !host.send(tool.id,"start")) break;
                for(int i=0;i<8 && host.active();i++){
                    host.waitForStartup();
                    if(!host.active()) break;
                    action=host.available(tool.id);
                    if("open".equals(action)) break;
                }
            }
            if(!"open".equals(action) || !host.active() || !host.send(tool.id,"open")) break;
            done++;
        }
        return done;
    }
}
