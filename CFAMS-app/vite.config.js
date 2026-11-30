import { defineConfig, loadEnv } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  if (process.env.UNI_PLATFORM === 'mp-weixin') {
    const deviceURL = (env.VITE_DEVICE_API_BASE_URL || '').trim()
    if (!deviceURL) {
      throw new Error('小程序服务地址为空。电脑本地调试请运行 npm run build:mp-weixin:local；正式构建请在 .env.production.local 配置 VITE_DEVICE_API_BASE_URL。')
    }
    let parsedURL
    try { parsedURL = new URL(deviceURL) } catch { /* 下面统一报告配置错误。 */ }
    if (!parsedURL || !['http:', 'https:'].includes(parsedURL.protocol)) {
      throw new Error('VITE_DEVICE_API_BASE_URL 必须是完整的 http:// 或 https:// 服务地址。')
    }
  }
  return {
    plugins: [
      (typeof uni === 'function' ? uni : uni.default)(),
      {
        name: 'cfams-weixin-domain-check',
        enforce: 'post',
        closeBundle() {
          if (process.env.UNI_PLATFORM !== 'mp-weixin') return
          const outputDir = process.env.UNI_OUTPUT_DIR
          if (!outputDir) throw new Error('无法定位微信小程序构建目录')
          // 私有配置也可能保存旧值，必须与本次构建环境保持一致。
          for (const name of ['project.config.json', 'project.private.config.json']) {
            const file = join(outputDir, name)
            const config = existsSync(file) ? JSON.parse(readFileSync(file, 'utf8')) : {}
            config.setting = { ...config.setting, urlCheck: mode !== 'development' }
            writeFileSync(file, JSON.stringify(config, null, 2) + '\n')
          }
        }
      }
    ],
    server: {
      port: 5174,
      proxy: {
        '/dev-api': {
          target: env.VITE_PROXY_TARGET || 'http://localhost:8081',
          changeOrigin: true,
          rewrite: path => path.replace(/^\/dev-api/, '')
        }
      }
    }
  }
})
