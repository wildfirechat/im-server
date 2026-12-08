package cn.wildfirechat.pojos;

/**
 * 操作日志。对应 t_oplog 表的一条记录，也是 oplog.callback 回调推送的JSON结构。
 */
public class OpLogEntry {
    /**
     * 操作者类型：用户
     */
    public static final int OPERATOR_USER = 0;
    /**
     * 操作者类型：机器人
     */
    public static final int OPERATOR_ROBOT = 1;
    /**
     * 操作者类型：频道
     */
    public static final int OPERATOR_CHANNEL = 2;
    /**
     * 操作者类型：管理员
     */
    public static final int OPERATOR_ADMIN = 3;

    /**
     * 操作者类型，取值见 OPERATOR_XXX
     */
    private int operatorType;
    /**
     * 操作者ID：用户/机器人为用户ID，频道为频道ID，管理员固定为 admin
     */
    private String operatorId;
    /**
     * 客户端ID，仅用户长连接操作有值
     */
    private String clientId;
    /**
     * 操作名：用户侧为topic（CONNECT/DISCONNECT表示连接/断开），HTTP侧为API路径
     */
    private String operation;
    /**
     * 操作目标，尽量从请求体中提取
     */
    private String target;
    /**
     * 请求数据摘要，最长4KB，密码/密钥已脱敏
     */
    private String data;
    /**
     * 操作者IP
     */
    private String ip;
    /**
     * 结果码，0为成功，其它为错误码
     */
    private int result;
    /**
     * 操作时间，毫秒时间戳
     */
    private long dt;

    public int getOperatorType() {
        return operatorType;
    }

    public void setOperatorType(int operatorType) {
        this.operatorType = operatorType;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public int getResult() {
        return result;
    }

    public void setResult(int result) {
        this.result = result;
    }

    public long getDt() {
        return dt;
    }

    public void setDt(long dt) {
        this.dt = dt;
    }
}
