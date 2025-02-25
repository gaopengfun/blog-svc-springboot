package com.genesis.blog.webapp.utils;

import java.util.Random;

public class RandomUtil {

    public static int getRandomNum(int max) {
        Random random = new Random();
        return random.nextInt(max + 1);
    }

}
