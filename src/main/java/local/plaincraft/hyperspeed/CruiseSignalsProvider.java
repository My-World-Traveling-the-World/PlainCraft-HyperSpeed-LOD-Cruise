package local.plaincraft.hyperspeed;

import net.shiroha233.roadweaver.api.outgoing.CruiseSignals;
import net.shiroha233.roadweaver.api.outgoing.CruiseSignalsRegistry;

/**
 * 把超速飞行的资源档位通过<b>标准 API</b> 公布给其它 mod。
 *
 * <p>原先区块预生成侧是 {@code Class.forName("local.plaincraft.hyperspeed.CruiseState")}
 * 再按方法名逐个试、取 {@code Method} 每 25 ms 反射调用。本类把那条链路换成编译期绑定的接口：
 * 方法改名会变成编译期错误，而不是运行期静默退回默认值。</p>
 *
 * <p>只做转发，<b>不在本类里加策略</b> —— 压到几个线程由消费方按自己的语义决定。</p>
 */
public final class CruiseSignalsProvider implements CruiseSignals {

    /** 注册表里的 id，不要去改。 */
    public static final String OWNER_ID = "hyperspeed";

    private CruiseSignalsProvider() {
    }

    /** 在客户端初始化时调用一次。 */
    public static void register() {
        CruiseSignalsRegistry.register(new CruiseSignalsProvider());
    }

    @Override
    public String ownerId() {
        return OWNER_ID;
    }

    @Override
    public boolean cpuProtectionActive() {
        return CruiseState.isCpuProtectionActive();
    }

    @Override
    public int sodiumBuilderThreadLimit() {
        return CruiseState.sodiumBuilderThreadLimit();
    }

    @Override
    public String resourceStageName() {
        return CruiseState.resourceStageName();
    }
}
