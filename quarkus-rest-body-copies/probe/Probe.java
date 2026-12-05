import com.sun.management.ThreadMXBean;
import com.sun.tools.attach.VirtualMachine;
import javax.management.JMX;
import javax.management.MBeanServerConnection;
import javax.management.ObjectName;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ThreadInfo;
import java.util.*;

/**
 * Exact allocated bytes per request of another JVM.
 * Usage: Probe <pid> <label> <url> <lgCpu> <warmup> <n> <windows> <bodyFile>...
 * Reads com.sun.management.ThreadMXBean.getTotalThreadAllocatedBytes() (all threads, live and terminated) of <pid>
 * over JMX before/after each h2load run of <n> sequential requests, and the per-thread deltas of the last window.
 */
public class Probe {
  static ThreadMXBean T;

  public static void main(String[] a) throws Exception {
    String pid = a[0], label = a[1], url = a[2], lgCpu = a[3];
    int warmup = Integer.parseInt(a[4]), n = Integer.parseInt(a[5]), windows = Integer.parseInt(a[6]);
    VirtualMachine vm = VirtualMachine.attach(pid);
    String addr = vm.startLocalManagementAgent();
    vm.detach();
    MBeanServerConnection c = JMXConnectorFactory.connect(new JMXServiceURL(addr)).getMBeanServerConnection();
    T = JMX.newMXBeanProxy(c, new ObjectName("java.lang:type=Threading"), ThreadMXBean.class);
    // cost of the probe itself, and of an idle JVM
    long p0 = T.getTotalThreadAllocatedBytes(), p1 = T.getTotalThreadAllocatedBytes(), p2 = T.getTotalThreadAllocatedBytes();
    Thread.sleep(2000);
    long p3 = T.getTotalThreadAllocatedBytes();
    System.out.printf("%s PROBE read-cost=%d,%d bytes idle-2s=%d bytes%n", label, p1 - p0, p2 - p1, p3 - p2);
    for (int f = 7; f < a.length; f++) {
      String body = a[f];
      long size = new java.io.File(body).length();
      load(url, lgCpu, body, warmup);
      for (int w = 0; w < windows; w++) {
        boolean last = w == windows - 1;
        Map<Long, Long> before = last ? perThread() : null;
        long b = T.getTotalThreadAllocatedBytes();
        load(url, lgCpu, body, n);
        long e = T.getTotalThreadAllocatedBytes();
        System.out.printf("%s size=%d window=%d n=%d bytes/request=%.1f%n", label, size, w, n, (double) (e - b) / n);
        if (last) {
          Map<Long, Long> after = perThread();
          StringBuilder sb = new StringBuilder();
          long sum = 0;
          List<long[]> d = new ArrayList<>();
          for (var en : after.entrySet()) {
            long delta = en.getValue() - before.getOrDefault(en.getKey(), 0L);
            sum += delta;
            d.add(new long[] {en.getKey(), delta});
          }
          d.sort((x, y) -> Long.compare(y[1], x[1]));
          for (int i = 0; i < Math.min(4, d.size()); i++) {
            ThreadInfo ti = T.getThreadInfo(d.get(i)[0]);
            sb.append(String.format(" [%s %.1f]", ti == null ? "?" : ti.getThreadName(), (double) d.get(i)[1] / n));
          }
          System.out.printf("%s size=%d per-thread(bytes/request, 2nd pass of n, live threads sum=%.1f):%s%n", label, size, (double) sum / n, sb);
        }
      }
    }
  }

  static Map<Long, Long> perThread() {
    long[] ids = T.getAllThreadIds();
    long[] bytes = T.getThreadAllocatedBytes(ids);
    Map<Long, Long> m = new HashMap<>();
    for (int i = 0; i < ids.length; i++) m.put(ids[i], bytes[i]);
    return m;
  }

  static void load(String url, String cpu, String body, int n) throws Exception {
    Process p = new ProcessBuilder("taskset", "-c", cpu, "h2load", "--h1", "-c", "1", "-t", "1", "-n", String.valueOf(n),
      "-d", body, "-H", "content-type: application/json", url).redirectErrorStream(true).start();
    String status = null, line;
    try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
      while ((line = r.readLine()) != null) if (line.startsWith("status codes:")) status = line;
    }
    p.waitFor();
    if (status == null || !status.startsWith("status codes: " + n + " 2xx")) {
      throw new IllegalStateException("load failed for " + body + ": " + status);
    }
  }
}
