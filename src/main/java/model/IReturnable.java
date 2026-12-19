package model;

import java.util.Date;

/**
 * 可归还接口：定义归还、逾期检查与罚款计算的行为契约。
 */
public interface IReturnable {

    /**
     * 执行归还操作。
     *
     * @param returnDate 归还日期
     * @return 是否归还成功（未借出或参数为 null 时返回 false）
     */
    boolean returnItem(Date returnDate);

    /**
     * 计算截至当前日期的逾期罚款金额（元）。
     */
    double calculateFine(Date currentDate);

    /**
     * 检查截至当前日期是否已逾期。
     */
    boolean isOverdue(Date currentDate);

    /**
     * 获取截至当前日期的逾期天数，未逾期返回 0；不足 1 天按 1 天计。
     */
    int getOverdueDays(Date currentDate);
}

