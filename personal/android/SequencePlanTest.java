package app.gentlevanguard.deck;

final class SequencePlanTest implements SequencePlan.Host {
    private boolean active=true, ready=false, reject=false, timeout=false;
    private String log="";
    public boolean active(){return active;}
    public String available(String id){return ready?"open":"start";}
    public boolean send(String id,String action){log+=id+"."+action+" ";return !reject;}
    public void waitForStartup(){ready=!timeout;}
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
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
        System.out.println("SequencePlan OK");
    }
}
