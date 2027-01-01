package cn.wildfirechat.sdk;

import cn.wildfirechat.sdk.utilities.AdminHttpUtils;

/**
 * 管理员配置类
 * <p>
 * 用于初始化管理员SDK的配置，包括IM服务器URL和密钥。
 * 在使用任何Admin功能之前，必须先调用initAdmin方法进行初始化。
 * </p>
 */
public class AdminConfig {
    /**
     * 初始化管理员配置（默认使用 v2 签名）
     * <p>
     * 在使用任何Admin功能之前，必须先调用此方法进行初始化。
     * </p>
     * @param url IM服务器地址，例如: http://your-im-server.com
     * @param secret 管理员密钥，在服务器配置中设置
     */
    public static void initAdmin(String url, String secret) {
        initAdmin(url, secret, true);
    }

    /**
     * 初始化管理员配置
     * <p>
     * 在使用任何Admin功能之前，必须先调用此方法进行初始化。
     * </p>
     * @param url IM服务器地址，例如: http://your-im-server.com
     * @param secret 管理员密钥，在服务器配置中设置
     * @param supportV2 是否使用 v2 签名；旧版本服务端不支持 v2，传 false 使用 v1
     */
    public static void initAdmin(String url, String secret, boolean supportV2) {
        AdminHttpUtils.init(url, secret, supportV2);
    }
}
