package com.example.orderdashboard;

import com.example.orderdashboard.model.Order;
import com.example.orderdashboard.repository.OrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class DataInitializer implements CommandLineRunner {

    private final OrderRepository orderRepository;

    public DataInitializer(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public void run(String... args) {
        if (orderRepository.count() > 0) {
            return;
        }
        generateMockData(200);
    }

    /**
     * 生成模拟订单数据
     * 包含历史数据和近30天数据，并在部分日期注入异常波动用于演示异常检测功能
     */
    public List<Order> generateMockData(int count) {
        List<Order> orders = new ArrayList<>();
        Random random = ThreadLocalRandom.current();

        String[] users = {"张三", "李四", "王五", "赵六", "陈七", "周八", "吴九", "郑十",
                          "钱十一", "孙十二", "周十三", "吴十四", "郑十五", "冯十六"};
        String[] categories = {"电子产品", "服装鞋帽", "食品饮料", "家居用品", "图书音像", "运动户外"};
        String[] statuses = {"已完成", "待发货", "已发货", "已取消"};

        String[][] products = {
            {"iPhone 15", "MacBook Pro", "AirPods Pro", "iPad Air", "Apple Watch", "华为Mate60", "小米14", "三星S24"},
            {"运动鞋", "牛仔裤", "T恤衫", "羽绒服", "休闲裤", "连衣裙", "羊毛衫", "冲锋衣"},
            {"有机牛奶", "坚果礼盒", "龙井茶叶", "进口咖啡", "蜂蜜柚子茶", "进口红酒", "保健品", "零食大礼包"},
            {"乳胶枕头", "智能台灯", "收纳箱", "窗帘", "地毯", "空气净化器", "扫地机器人", "加湿器"},
            {"Java编程思想", "百年孤独", "三体", "人类简史", "小王子", "深度学习", "经济学原理", "红楼梦"},
            {"瑜伽垫", "跑步机", "篮球", "登山包", "骑行头盔", "羽毛球拍", "哑铃", "健身器材"}
        };

        LocalDate today = LocalDate.now();
        // 历史数据：90天前 到 30天前，每天 2-5 单（正常水平）
        // 近期数据：30天前 到 今天，每天 3-8 单（正常波动）
        // 并在特定日期注入异常：
        //   - 昨天：订单量骤降（模拟异常）
        //   - 3天前：销售额异常高（大促模拟）
        //   - 5天前：取消率高导致转化率低

        // 先生成90天历史正常数据
        LocalDate historyStart = today.minusDays(90);
        LocalDate normalStart = today.minusDays(14);

        for (LocalDate date = historyStart; date.isBefore(normalStart); date = date.plusDays(1)) {
            int dailyCount = 2 + random.nextInt(4); // 每天2-5单
            orders.addAll(generateDailyOrders(date, dailyCount, users, categories, products,
                    statuses, random, 0.15)); // 取消率约15%
        }

        // 近14天正常数据
        for (LocalDate date = normalStart; date.isBefore(today.minusDays(5)); date = date.plusDays(1)) {
            int dailyCount = 3 + random.nextInt(6); // 每天3-8单
            orders.addAll(generateDailyOrders(date, dailyCount, users, categories, products,
                    statuses, random, 0.12));
        }

        // 5天前：高取消率（转化率低异常）
        orders.addAll(generateDailyOrders(today.minusDays(5), 6, users, categories, products,
                statuses, random, 0.55)); // 55%取消率

        // 4天前：正常
        orders.addAll(generateDailyOrders(today.minusDays(4), 5, users, categories, products,
                statuses, random, 0.1));

        // 3天前：销售额异常高（大单较多模拟大促）
        orders.addAll(generateHighSalesDay(today.minusDays(3), users, categories, products,
                statuses, random));

        // 2天前：正常
        orders.addAll(generateDailyOrders(today.minusDays(2), 6, users, categories, products,
                statuses, random, 0.1));

        // 昨天（today-1）：订单量骤降异常
        orders.addAll(generateDailyOrders(today.minusDays(1), 1, users, categories, products,
                statuses, random, 0.0));

        // 限制生成总数为count（如果需要更少）
        if (orders.size() > count) {
            orders = orders.subList(0, count);
        }

        orderRepository.saveAll(orders);
        return orders;
    }

    /** 生成某一天的正常订单 */
    private List<Order> generateDailyOrders(LocalDate date, int count, String[] users,
            String[] categories, String[][] products, String[] statuses, Random random, double cancelRate) {
        List<Order> orders = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int catIdx = random.nextInt(categories.length);
            String orderId = "ORD" + String.format("%08d", Math.abs(random.nextInt(99999999)));
            String userName = users[random.nextInt(users.length)];
            String category = categories[catIdx];
            String productName = products[catIdx][random.nextInt(products[catIdx].length)];
            BigDecimal amount = BigDecimal.valueOf(random.nextDouble() * 4000 + 100)
                    .setScale(2, RoundingMode.HALF_UP);
            String status;
            double r = random.nextDouble();
            if (r < cancelRate) {
                status = "已取消";
            } else if (r < cancelRate + 0.25) {
                status = "待发货";
            } else if (r < cancelRate + 0.5) {
                status = "已发货";
            } else {
                status = "已完成";
            }
            LocalDateTime orderTime = date.atTime(random.nextInt(22) + 1, random.nextInt(60));
            orders.add(new Order(orderId, userName, productName, category, amount, status, orderTime));
        }
        return orders;
    }

    /** 生成高销售额日（大促/大单） */
    private List<Order> generateHighSalesDay(LocalDate date, String[] users,
            String[] categories, String[][] products, String[] statuses, Random random) {
        List<Order> orders = new ArrayList<>();
        // 正常3-5单
        orders.addAll(generateDailyOrders(date, 4, users, categories, products, statuses, random, 0.05));
        // 加大额订单（电子产品类大单）
        for (int i = 0; i < 8; i++) {
            String orderId = "ORD" + String.format("%08d", Math.abs(random.nextInt(99999999)));
            String userName = users[random.nextInt(users.length)];
            BigDecimal amount = BigDecimal.valueOf(random.nextDouble() * 15000 + 8000)
                    .setScale(2, RoundingMode.HALF_UP);
            LocalDateTime orderTime = date.atTime(random.nextInt(22) + 1, random.nextInt(60));
            orders.add(new Order(orderId, userName,
                    products[0][random.nextInt(products[0].length)],
                    "电子产品", amount, "已完成", orderTime));
        }
        return orders;
    }
}
