import com.sun.tools.attach.AgentInitializationException;
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.io.File;

// R462 test-only direct Attach API helper. The production AttachMain
// intentionally does not permit synthetic --tick-probe admission.
public final class R462NativeTickAttach {
    public static void main(String[] args) throws Exception {
        if(!"1".equals(System.getenv("SLINKYWINKY_R462_TICK_FIXTURE")) ||
           args.length!=2 || !args[0].matches("[0-9]{1,10}"))
            throw new IllegalArgumentException("R462 fixture admission rejected");
        final File agent=new File(args[1]).getCanonicalFile();
        if(!agent.isAbsolute() || !agent.isFile() ||
           !"slinkywinky_agent.dll".equalsIgnoreCase(agent.getName()))
            throw new IllegalArgumentException("R462 exact native agent missing");
        boolean fixture=false;
        for(VirtualMachineDescriptor candidate:VirtualMachine.list())
            if(args[0].equals(candidate.id()) &&
               candidate.displayName().startsWith("R462NativeTickTarget"))
                fixture=true;
        if(!fixture)throw new IllegalArgumentException(
            "R462 refuses any JVM other than the synthetic tick target");
        final VirtualMachine vm=VirtualMachine.attach(args[0]);
        try {
            try {
                vm.loadAgentPath(agent.getPath(),"minecraft-ticks");
                System.out.println("R462_DIRECT_NATIVE_TICK_ATTACH_ACCEPTED");
            } catch(AgentInitializationException refused) {
                System.out.println("R462_DIRECT_NATIVE_TICK_ATTACH_REFUSED");
            }
        } finally {
            vm.detach();
        }
    }
}
