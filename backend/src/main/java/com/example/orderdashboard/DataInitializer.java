package com.example.orderdashboard;

import com.example.orderdashboard.model.Order;
import com.example.orderdashboard.repository.OrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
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
        generateMockData(50);
    }

    public List<Order> generateMockData(int count) {
        List<Order> orders = new ArrayList<>();
        Random random = ThreadLocalRandom.current();

        String[] users = {"张三", "李四", "王五", "赵六", "陈七", "周八", "吴九", "郑十"};
        String[] categories = {"电子产品", "服装鞋帽", "食品饮料", "家居用品", "图书音像", "运动户外"};
        String[] statuses = {"已完成", "待发货", "已发货", "已取消"};

        String[][] products = {
            {"iPhone 15", "MacBook Pro", "AirPods Pro", "iPad Air", "Apple Watch"},
            {"运动鞋", "牛仔裤", "T恤衫", "羽绒服", "休闲裤"},
            {"有机牛奶", "坚果礼盒", "龙井茶叶", "进口咖啡", "蜂蜜柚子茶"},
            {"乳胶枕头", "智能台灯", "收纳箱", "窗帘", "地毯"},
            {"Java编程思想", "百年孤独", "三体", "人类简史", "小王子"},
            {"瑜伽垫", "跑步机", "篮球", "登山包", "骑行头盔"}
        };

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime baseTime = LocalDateTime.of(2025, 1, 1, 0, 0, 0);

        for (int i = 0; i < count; i++) {
            int catIdx = random.nextInt(categories.length);
            String orderId = "ORD" + String.format("%06d", System.currentTimeMillis() % 1000000 + i);
            String userName = users[random.nextInt(users.length)];
            String category = categories[catIdx];
            String productName = products[catIdx][random.nextInt(products[catIdx].length)];
            BigDecimal amount = BigDecimal.valueOf(random.nextDouble() * 9000 + 100)
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            String status = statuses[random.nextInt(statuses.length)];
            LocalDateTime orderTime = baseTime.plusDays(random.nextInt(365))
                    .plusHours(random.nextInt(24))
                    .plusMinutes(random.nextInt(60));

            Order order = new Order(orderId, userName, productName, category, amount, status, orderTime);
            orders.add(order);
        }

        orderRepository.saveAll(orders);
        return orders;
    }
}
