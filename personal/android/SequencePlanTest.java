package app.gentlevanguard.deck;

final class SequencePlanTest implements SequencePlan.Host {
    private boolean active=true, ready=false, reject=false, timeout=false;
    private String log="";
    public boolean active(){return active;}
    public String available(String id){return ready?"open":"start";}
    public boolean send(String id,String action){log+=id+"."+action+" ";return !reject;}
    public void waitForStartup(){ready=!timeout;}
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static final class Clock implements SequencePlan.Watch {
        long time;
        long cancelAt=Long.MAX_VALUE;
        boolean[] samples={true};
        public long now(){return time;}
        public boolean active(){return time<cancelAt;}
        public boolean muted(){return samples[Math.min(samples.length-1,(int)(time/1000))];}
        public void tick(int remaining){check(remaining>0);time+=1000;}
    }
    public static void main(String[] args) throws Exception {
        check(new SequencePlan("music,music").size()==0);
        check(new SequencePlan("agenda,unknown").size()==0);
        SequencePlan plan=new SequencePlan("music,agenda,command");
        plan.up(1);
        plan.remove(1);
        check(plan.save().equals("agenda,command"));
        SequencePlanTest host=new SequencePlanTest();
        check(plan.run(host)==2 && host.log.equals("agenda.start agenda.open command.open "));
        host=new SequencePlanTest();
        host.reject=true;
        check(plan.run(host)==0 && host.log.equals("agenda.start "));
        host=new SequencePlanTest();
        host.timeout=true;
        check(plan.run(host)==0 && host.log.equals("agenda.start "));
        host=new SequencePlanTest();
        check(new SequencePlan("command").run(host)==0 && host.log.isEmpty());
        host.active=false;
        check(plan.run(host)==0 && host.log.isEmpty());
        host=new SequencePlanTest();
        check(plan.run(host,true)==0 && host.log.isEmpty());
        host.ready=true;
        check(plan.run(host,true)==2 && host.log.equals("agenda.open command.open "));
        check(SequencePlan.Trigger.load("invalid")==SequencePlan.Trigger.MANUAL);
        for(SequencePlan.Trigger trigger:SequencePlan.Trigger.values()){
            Clock clock=new Clock();
            check(SequencePlan.awaitPreview(clock,trigger)==(trigger!=SequencePlan.Trigger.MUTE));
            check(clock.time==trigger.seconds*1000L);
            if(trigger!=SequencePlan.Trigger.MANUAL){
                clock=new Clock();
                clock.cancelAt=3000;
                check(!SequencePlan.awaitPreview(clock,trigger) && clock.time==3000);
            }
        }
        Clock clock=new Clock();
        clock.samples=new boolean[]{true,false,false,true};
        check(SequencePlan.awaitPreview(clock,SequencePlan.Trigger.MUTE) && clock.time==3000);
        System.out.println("SequencePlan OK: compatibility, conditions, timers, mute transition, cancellation");
    }
}
