package io.student.rangiffler.utils;

import com.microsoft.playwright.Locator;

/**
 * Ожидание загрузки картинок внутри элемента перед скриншотом. Картинки без {@code src} (React не
 * выставляет пустой атрибут) не ждём: у них нет события {@code load}.
 */
public final class ImagesLoaded {

  private ImagesLoaded() {
  }

  public static void await(Locator root) {
    root.locator("img[src]").evaluateAll("""
        imgs => Promise.all(imgs.map(img => {
          if (img.complete) {
            return img.naturalWidth > 0
              ? undefined
              : Promise.reject(new Error('image failed to load: ' + img.src));
          }
          return new Promise((resolve, reject) => {
            img.addEventListener('load', () => resolve(), { once: true });
            img.addEventListener('error', () => reject(new Error('image failed to load: ' + img.src)), { once: true });
          });
        }))
        """);
  }
}
