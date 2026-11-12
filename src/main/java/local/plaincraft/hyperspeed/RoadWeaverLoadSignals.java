package local.plaincraft.hyperspeed;

import net.shiroha233.roadweaver.api.outgoing.LoadKind;
import net.shiroha233.roadweaver.api.outgoing.RoadLoadSignals;
import net.shiroha233.roadweaver.api.outgoing.RoadLoadSignalsRegistry;

/**
 * 把超速飞行的「CPU 保护」状态以 <b>RoadWeaver 标准 API</b> 暴露出去。
 *
 * <h2>替代了什么</h2>
 * <p>改造前，RoadWeaver 与 c2me QoS 都在用<b>硬编码反射</b>探测本类所在 mod 的状态：</p>
 * <pre>
 * RoadWeaver RuntimeLoadPolicy: "local.plaincraft.hyperspeed.CruiseState", "isCpuProtectionActive"
 * c2me QoS   RuntimeLimiter:    "local.plaincraft.hyperspeed.CruiseState", "isCpuProtectionActive"
 * </pre>
 * <p>那是「静默失效」的典型：本 mod 哪天改了方法名，两边都只会安静地退回默认线程数，
 * 表现为「超速飞行时道路还是很卡」，而且谁都不会报错。</p>
 *
 * <p>实现 {@link RoadLoadSignals} 之后，<b>改方法名会在本仓库编译期就报错</b>。</p>
 *
 * <h2>实现约束</h2>
 * <ul>
 *   <li>{@link #ownerId()} 必须是 {@code "hyperspeed"} —— RoadWeaver 侧的
 *       {@code LoadSignalBridge} 按这个 id 匹配，写成别的会被当成「无 provider」而回退反射；</li>
 *   <li>所有方法可能被任意线程调用，必须<b>无锁、不阻塞</b>；</li>
 *   <li>本类只读取 {@link CruiseState} 的现成静态字段，不引入任何新的状态。</li>
 * </ul>
 */
public final class RoadWeaverLoadSignals implements RoadLoadSignals {

    /** RoadWeaver 侧约定的注册 id，不要改。 */
    public static final String OWNER_ID = "hyperspeed";

    private RoadWeaverLoadSignals() {
    }

    /** 在 mod 初始化时调用一次。 */
    public static void register() {
        RoadLoadSignalsRegistry.register(new RoadWeaverLoadSignals());
    }

    @Override
    public String ownerId() {
        return OWNER_ID;
    }

    @Override
    public LoadKind kind() {
        return LoadKind.CRUISE;
    }

    /**
     * 巡航的 CPU 保护期视为「忙碌」。
     *
     * <p>注意：这里<b>故意</b>不把「正在高速飞行」当成 busy，而是用
     * {@link CruiseState#isCpuProtectionActive()} —— 后者是既有判定，
     * 已经包含了速度/区块压力等条件。用别的口径会改变 RoadWeaver 的线程决策。</p>
     */
    @Override
    public boolean busy() {
        return CruiseState.isCpuProtectionActive();
    }

    @Override
    public boolean cpuProtection() {
        return CruiseState.isCpuProtectionActive();
    }
}
