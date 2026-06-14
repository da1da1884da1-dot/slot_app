package jp.ac.ritsumei.ise.phy.exp2.is0792sk.yourjuggler;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import java.util.Random;

public class MySurfaceView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private SurfaceHolder sHolder;
    private Thread thread;
    private volatile boolean isRunningThread = false;
    private Random random = new Random();

    private int[] reels = {0, 0, 0};
    private boolean[] isReelRunning = {true, true, true};
    private int[] target = {0, 0, 0};
    private int winCount = 0;
    private String statusMsg = "3回連続でターゲットを揃えろ！";
    private boolean isGameOver = false;

    private float[] buttonCenterX = new float[3];
    private float[] buttonCenterY = new float[3];
    private float buttonRadius;
    private RectF resetBtnRect = new RectF(); // 再スタートボタンの範囲

    @RequiresApi(api = Build.VERSION_CODES.HONEYCOMB)
    public MySurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        sHolder = getHolder();
        sHolder.addCallback(this);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        setNewTarget();
    }

    private void setNewTarget() {
        for (int i = 0; i < 3; i++) target[i] = random.nextInt(10);
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        isRunningThread = true;
        thread = new Thread(this);
        thread.start();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder h, int f, int w, int h2) {}

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        isRunningThread = false;
        if (thread != null) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            thread = null;
        }
    }

    @Override
    public void run() {
        while (isRunningThread) {
            if (sHolder.getSurface().isValid()) {
                updateGame();//数値の更新
                drawCanvas();//画面の更新
            }
            try {
                Thread.sleep(100);//約0.1秒ごとに表示
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void updateGame() {
        for (int i = 0; i < 3; i++) {
            if (isReelRunning[i]) {
                reels[i] = (reels[i] + 1) % 10;//数値を1増やし，10で割った余りを代入することで0~9を循環させる
            }
        }
        // 全て止まっているかチェック
        isGameOver = !isReelRunning[0] && !isReelRunning[1] && !isReelRunning[2];
    }

    private void drawCanvas() {
        Canvas canvas = sHolder.lockCanvas();
        if (canvas != null) {
            try {
                canvas.drawColor(Color.BLACK);
                Paint p = new Paint();
                p.setAntiAlias(true);

                float w = canvas.getWidth();
                float h = canvas.getHeight();

                // ターゲット表示
                p.setColor(Color.YELLOW);
                p.setTextSize(w * 0.08f);
                canvas.drawText("TARGET: " + target[0] + " " + target[1] + " " + target[2], w * 0.1f, h * 0.15f, p);

                // リールと停止ボタン
                buttonRadius = w * 0.12f;
                for (int i = 0; i < 3; i++) {
                    float x = w * (0.2f + i * 0.3f);
                    float y = h * 0.5f;

                    // 数字描画
                    p.setColor(Color.WHITE);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(w * 0.25f);
                    canvas.drawText(String.valueOf(reels[i]), x, y, p);

                    // 停止ボタン
                    buttonCenterX[i] = x;
                    buttonCenterY[i] = h * 0.75f;
                    p.setColor(isReelRunning[i] ? Color.RED : Color.DKGRAY);
                    canvas.drawCircle(buttonCenterX[i], buttonCenterY[i], buttonRadius, p);
                }

                // メッセージ表示
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(Color.WHITE);
                p.setTextSize(w * 0.06f);
                canvas.drawText(statusMsg, w * 0.1f, h * 0.3f, p);
                canvas.drawText("連続成功: " + winCount, w * 0.1f, h * 0.38f, p);

                //  再スタートボタン (ゲーム終了時のみ表示)
                if (isGameOver) {
                    float btnW = w * 0.7f;
                    float btnH = h * 0.1f;
                    resetBtnRect.set((w - btnW) / 2, h * 0.85f, (w + btnW) / 2, h * 0.95f);

                    p.setColor(Color.rgb(0, 150, 255)); // 鮮やかな青
                    canvas.drawRoundRect(resetBtnRect, 20, 20, p);

                    p.setColor(Color.WHITE);
                    p.setTextSize(w * 0.07f);
                    p.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("再挑戦", w / 2, resetBtnRect.centerY() + (w * 0.025f), p);
                }

            } finally {
                sHolder.unlockCanvasAndPost(canvas);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float tx = event.getX();//タッチされたx座標
            float ty = event.getY();//タッチされたy座標

            if (!isGameOver) {
                // プレイ中：停止ボタンの判定
                for (int i = 0; i < 3; i++) {
                    float dx = tx - buttonCenterX[i];
                    float dy = ty - buttonCenterY[i];
                    //ピタゴラスの定理を用いて距離を計算し，半径と比較
                    if (Math.sqrt(dx * dx + dy * dy) <= buttonRadius) {
                        if (isReelRunning[i]) {
                            isReelRunning[i] = false;
                            //すべて停止した場合のクリア判定処理
                            if (!isReelRunning[0] && !isReelRunning[1] && !isReelRunning[2]) {
                                checkResult();
                            }
                        }
                    }
                }
            } else {
                // 終了後：再スタートボタンの判定
                if (resetBtnRect.contains(tx, ty)) {
                    resetGame();
                }
            }
        }
        return true;
    }

    private void checkResult() {
        //3つのリールすべてがターゲットと一致しているか判定
        if (reels[0] == target[0] && reels[1] == target[1] && reels[2] == target[2]) {
            winCount++;//成功回数を加算
            //3回連続成功でゲームクリア
            if (winCount >= 3) statusMsg = " ゲームクリア🏆流石！！！";
            else statusMsg = "成功！あと " + (3 - winCount) + " 回 ";
        } else {
            winCount = 0;//失敗したら連続記録をリセット
            statusMsg = "失敗！";
        }
    }

    private void resetGame() {
        setNewTarget();
        for (int i = 0; i < 3; i++) isReelRunning[i] = true;
        isGameOver = false;
        statusMsg = "ターゲットを狙え！";
    }
}