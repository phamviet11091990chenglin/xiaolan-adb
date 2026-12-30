/*
 * 小蓝ADB (xiaolan.root) - modified version of Dirty2Adb 4.7
 * Original Dirty2Adb author: 青; original DFRoot author: @diabl0w
 * Modifications released under GNU GPL v2.0 (GPL-2.0). See LICENSE.
 */
package xiaolan.root;

/**
 * 本地私有配置（不随源码公开真实密钥）。
 *
 * 如需启用应用内蒲公英自动更新，请在此填写自己的蒲公英 API Key 与 App Key；
 * 留空时自动更新检查会被跳过，其余功能不受影响。
 */
final class PrivateConfig {
    static final String PGYER_API_KEY = "";
    static final String PGYER_APP_KEY = "";

    private PrivateConfig() {
    }
}
