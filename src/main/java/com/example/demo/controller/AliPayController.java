package com.example.demo.controller;

import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.example.demo.controller.config.AlipayProperties;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("api/pay/alipay")
public class AliPayController {

    @Resource
    private AlipayProperties aliPayProperties;

    /**
     * 创建支付订单
     * @return
     * @throws Exception
     */
    @GetMapping("/createOrderTest")
    public String createOrderTest() throws Exception {
        String outTradeNo = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(1000, 10000);

        //1.先根据前端传入的商品信息和用户信息创建订单
        AlipayClient alipayClient = new DefaultAlipayClient(
                aliPayProperties.getGateway(),
                aliPayProperties.getAppId(),
                aliPayProperties.getPrivateKey(),
                "json",
                "UTF-8",
                aliPayProperties.getAlipayPublicKey(),
                "RSA2"
        );

        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        request.setNotifyUrl(aliPayProperties.getNotifyUrl());
        request.setReturnUrl(aliPayProperties.getReturnUrl());

        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("total_amount", "1.00");
        bizContent.put("subject", "测试订单");
        bizContent.put("product_code", "QUICK_WAP_WAY");
        bizContent.put("timeout_express","5m");//设置过期时间

        request.setBizContent(bizContent.toJSONString());

        String form = alipayClient.pageExecute(request).getBody();

        return form;
    }

    /**
     * 回调接口
     * @param request
     * @return
     * @throws Exception
     */
    @PostMapping("/notify")
    public String notify(HttpServletRequest request) throws Exception {

        System.out.println("执行回调notify");

        Map<String, String> params = new HashMap<>();
        request.getParameterMap().forEach((k, v) -> params.put(k, v[0]));

        boolean signVerified = AlipaySignature.rsaCheckV1(
                params,
                aliPayProperties.getAlipayPublicKey(),
                "UTF-8",
                "RSA2"
        );

        if (signVerified) {
            String tradeNo = params.get("trade_no");//支付宝交易号
            String sellerId = params.get("seller_id");//卖家支付宝用户号
            String outTradeNo = params.get("out_trade_no");//商户订单号
            String tradeStatus = params.get("trade_status");//交易状态（TRADE_SUCCESS表示成功）
            System.out.println("卖家支付宝用户号: " + sellerId);
            //通过订单号查询对应订单进行状态更新
            if ("TRADE_SUCCESS".equals(tradeStatus)) {
                return "success";
            }else if ("TRADE_FINISHED".equals(tradeStatus)) {
                return "fail";
            }
        }
        return "fail";
    }


    /**
     * 支付完成返回接口
     * @return
     * @throws Exception
     */
    @GetMapping("/return")
    public String test() throws Exception {
        return "hello，success";
    }
}
