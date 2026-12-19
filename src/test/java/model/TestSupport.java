package model;

import java.util.Calendar;
import java.util.Date;

/**
 * 测试用日期工具：固定时钟，避免依赖系统当前时间。
 */
final class TestSupport {

    private TestSupport() {
    }

    /** 构造本地时区指定年月日时分（秒与毫秒为 0）的日期，月份从 1 开始。 */
    static Date date(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    /** 按自然日增加天数（与业务代码计算应还日期的方式一致）。 */
    static Date plusDays(Date base, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(base);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    /** 精确增加小时数（毫秒级），用于逾期时长边界测试。 */
    static Date plusHours(Date base, int hours) {
        return new Date(base.getTime() + hours * 60L * 60L * 1000L);
    }

    /** 精确增加分钟数。 */
    static Date plusMinutes(Date base, int minutes) {
        return new Date(base.getTime() + minutes * 60L * 1000L);
    }
}

