import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GeometricPortraitGenerator {

    private static final int TARGET_SIZE = 1000;
    private static final int DOT_SIZE = 6;        // 圆点大小
    private static final int DOT_SPACING = 8;     // 圆点间距
    private static final int EDGE_THRESHOLD = 30; // 边缘检测阈值

    public static void main(String[] args) {
        System.out.println("=== 圆点轮廓肖像生成器 ===");
        System.out.println("生成风格: 黑色圆点勾勒轮廓");
        System.out.println("=================================\n");

        try {
            // 1. 查找并读取图片
            System.out.println("[步骤1] 查找图片文件...");
            File inputFile = findImageFile();

            if (inputFile == null) {
                System.out.println("请将照片文件放在以下位置之一：");
                System.out.println("1. 项目根目录");
                System.out.println("2. src 文件夹旁边");
                System.out.println("3. 桌面（然后拖拽到IntelliJ中）");
                return;
            }

            System.out.println("✅ 找到图片: " + inputFile.getName());

            // 2. 读取图片
            System.out.println("\n[步骤2] 读取和处理图片...");
            BufferedImage originalImage = ImageIO.read(inputFile);

            if (originalImage == null) {
                System.out.println("❌ 无法读取图片，请检查格式（支持JPG、PNG）");
                return;
            }

            System.out.println("原始尺寸: " + originalImage.getWidth() + "x" + originalImage.getHeight());

            // 3. 转换为灰度图以便边缘检测
            BufferedImage grayImage = convertToGray(originalImage);

            // 4. 检测边缘点
            System.out.println("\n[步骤3] 检测轮廓边缘...");
            List<Point> edgePoints = detectEdgePoints(grayImage);
            System.out.println("检测到 " + edgePoints.size() + " 个边缘点");

            // 5. 生成圆点轮廓肖像
            System.out.println("\n[步骤4] 生成圆点轮廓...");
            BufferedImage dotPortrait = createDotPortrait(edgePoints, originalImage);

            // 6. 保存结果
            System.out.println("\n[步骤5] 保存结果...");
            File outputFile = new File("dot_portrait.png");
            ImageIO.write(dotPortrait, "PNG", outputFile);

            System.out.println("\n" + "=".repeat(50));
            System.out.println("🎉 圆点轮廓肖像生成完成!");
            System.out.println("📁 保存位置: " + outputFile.getAbsolutePath());
            System.out.println("🖼️  图片尺寸: 1000x1000 像素");
            System.out.println("● 圆点数量: " + edgePoints.size() + " 个");
            System.out.println("=".repeat(50));

            // 7. 额外保存一个预览版（小圆点）
            System.out.println("\n[额外] 生成精致版（小圆点）...");
            BufferedImage finePortrait = createFineDotPortrait(edgePoints, originalImage);
            File fineOutput = new File("dot_portrait_fine.png");
            ImageIO.write(finePortrait, "PNG", fineOutput);
            System.out.println("精致版已保存: " + fineOutput.getName());

        } catch (IOException e) {
            System.err.println("错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // 查找图片文件（支持多种位置和格式）
    private static File findImageFile() {
        String[] possibleNames = {
                "input_photo.jpg", "photo.jpg", "input.jpg", "portrait.jpg",
                "input_photo.png", "photo.png", "input.png", "portrait.png"
        };

        // 先检查当前目录
        for (String name : possibleNames) {
            File file = new File(name);
            if (file.exists()) {
                return file;
            }
        }

        // 检查项目根目录
        String projectDir = System.getProperty("user.dir");
        for (String name : possibleNames) {
            File file = new File(projectDir + "/" + name);
            if (file.exists()) {
                return file;
            }
        }

        return null;
    }

    // 转换为灰度图像
    private static BufferedImage convertToGray(BufferedImage original) {
        BufferedImage grayImage = new BufferedImage(
                original.getWidth(), original.getHeight(), BufferedImage.TYPE_BYTE_GRAY);

        Graphics2D g = grayImage.createGraphics();
        g.drawImage(original, 0, 0, null);
        g.dispose();

        return grayImage;
    }

    // 检测边缘点 - Sobel算子边缘检测
    private static List<Point> detectEdgePoints(BufferedImage grayImage) {
        List<Point> edgePoints = new ArrayList<>();
        int width = grayImage.getWidth();
        int height = grayImage.getHeight();

        // Sobel算子
        int[][] sobelX = {{-1, 0, 1}, {-2, 0, 2}, {-1, 0, 1}};
        int[][] sobelY = {{1, 2, 1}, {0, 0, 0}, {-1, -2, -1}};

        // 调整原图到目标尺寸并检测边缘
        double scaleX = (double) TARGET_SIZE / width;
        double scaleY = (double) TARGET_SIZE / height;

        // 对原图进行下采样检测，提高性能
        int step = Math.max(1, Math.min(width, height) / 500);

        for (int y = step; y < height - step; y += step) {
            for (int x = step; x < width - step; x += step) {
                // 计算Sobel梯度
                int gx = 0, gy = 0;

                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int pixelX = Math.min(Math.max(x + dx, 0), width - 1);
                        int pixelY = Math.min(Math.max(y + dy, 0), height - 1);

                        int gray = new Color(grayImage.getRGB(pixelX, pixelY)).getRed();

                        gx += gray * sobelX[dy + 1][dx + 1];
                        gy += gray * sobelY[dy + 1][dx + 1];
                    }
                }

                // 计算梯度幅度
                int gradient = (int) Math.sqrt(gx * gx + gy * gy);

                // 如果梯度大于阈值，认为是边缘点
                if (gradient > EDGE_THRESHOLD) {
                    // 转换到目标尺寸坐标
                    int targetX = (int)(x * scaleX);
                    int targetY = (int)(y * scaleY);

                    // 确保坐标在范围内
                    targetX = Math.max(0, Math.min(TARGET_SIZE - 1, targetX));
                    targetY = Math.max(0, Math.min(TARGET_SIZE - 1, targetY));

                    edgePoints.add(new Point(targetX, targetY));
                }
            }
        }

        return edgePoints;
    }

    // 创建圆点轮廓肖像
    private static BufferedImage createDotPortrait(List<Point> edgePoints, BufferedImage original) {
        BufferedImage portrait = new BufferedImage(
                TARGET_SIZE, TARGET_SIZE, BufferedImage.TYPE_INT_ARGB);

        Graphics2D g2d = portrait.createGraphics();

        // 设置高质量渲染
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // 1. 绘制白色背景
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, TARGET_SIZE, TARGET_SIZE);

        System.out.println("   正在绘制 " + edgePoints.size() + " 个圆点...");

        // 2. 绘制黑色圆点轮廓
        g2d.setColor(Color.BLACK);

        // 使用Set来避免重复绘制太近的点
        java.util.Set<String> drawnPoints = new java.util.HashSet<>();

        for (Point p : edgePoints) {
            int gridX = p.x / DOT_SPACING;
            int gridY = p.y / DOT_SPACING;
            String key = gridX + "," + gridY;

            // 如果这个网格位置还没有点，绘制一个点
            if (!drawnPoints.contains(key)) {
                // 调整圆点位置到网格中心
                int drawX = gridX * DOT_SPACING;
                int drawY = gridY * DOT_SPACING;

                // 绘制实心圆点
                g2d.fillOval(drawX - DOT_SIZE/2, drawY - DOT_SIZE/2, DOT_SIZE, DOT_SIZE);

                drawnPoints.add(key);
            }
        }

        // 3. 添加一些密度调整，让人物更清晰
        enhancePortrait(g2d, edgePoints, drawnPoints);

        // 4. 添加标题
        g2d.setColor(new Color(100, 100, 100, 150));
        g2d.setFont(new Font("Microsoft YaHei", Font.BOLD, 36));
        g2d.drawString("Dot Portrait", TARGET_SIZE - 300, TARGET_SIZE - 50);

        g2d.dispose();

        return portrait;
    }

    // 创建精致版（小圆点）
    private static BufferedImage createFineDotPortrait(List<Point> edgePoints, BufferedImage original) {
        BufferedImage portrait = new BufferedImage(
                TARGET_SIZE, TARGET_SIZE, BufferedImage.TYPE_INT_ARGB);

        Graphics2D g2d = portrait.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 白色背景
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, TARGET_SIZE, TARGET_SIZE);

        // 绘制更小的圆点（2像素）
        g2d.setColor(Color.BLACK);

        java.util.Set<String> drawnPoints = new java.util.HashSet<>();
        int fineSpacing = 4; // 更密的间距

        for (Point p : edgePoints) {
            int gridX = p.x / fineSpacing;
            int gridY = p.y / fineSpacing;
            String key = gridX + "," + gridY;

            if (!drawnPoints.contains(key)) {
                int drawX = gridX * fineSpacing;
                int drawY = gridY * fineSpacing;

                // 绘制小圆点
                g2d.fillOval(drawX - 1, drawY - 1, 2, 2);

                drawnPoints.add(key);
            }
        }

        g2d.dispose();
        return portrait;
    }

    // 增强肖像 - 在关键部位增加圆点密度
    private static void enhancePortrait(Graphics2D g2d, List<Point> edgePoints, java.util.Set<String> drawnPoints) {
        // 计算中心点（假设面部在中心）
        int centerX = TARGET_SIZE / 2;
        int centerY = TARGET_SIZE / 3 + 100;

        // 在面部区域增加一些额外的点
        g2d.setColor(Color.BLACK);

        // 模拟面部特征区域
        int[][] featureAreas = {
                {centerX - 150, centerY - 100, 300, 200}, // 面部轮廓
                {centerX - 80, centerY - 30, 40, 40},     // 左眼区域
                {centerX + 40, centerY - 30, 40, 40},     // 右眼区域
                {centerX - 30, centerY + 40, 60, 60},     // 鼻子区域
                {centerX - 60, centerY + 120, 120, 40}    // 嘴巴区域
        };

        // 在这些区域添加额外的点
        for (int[] area : featureAreas) {
            int x = area[0], y = area[1], w = area[2], h = area[3];

            for (int i = 0; i < 50; i++) {
                int pointX = x + (int)(Math.random() * w);
                int pointY = y + (int)(Math.random() * h);

                int gridX = pointX / DOT_SPACING;
                int gridY = pointY / DOT_SPACING;
                String key = gridX + "," + gridY;

                if (!drawnPoints.contains(key)) {
                    int drawX = gridX * DOT_SPACING;
                    int drawY = gridY * DOT_SPACING;

                    // 绘制稍小的点
                    g2d.fillOval(drawX - DOT_SIZE/3, drawY - DOT_SIZE/3, DOT_SIZE/2, DOT_SIZE/2);
                    drawnPoints.add(key);
                }
            }
        }
    }

    // 简单的Point类
    static class Point {
        int x, y;
        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
}