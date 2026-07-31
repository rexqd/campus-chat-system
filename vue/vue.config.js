const { defineConfig } = require('@vue/cli-service')
module.exports = defineConfig({
  transpileDependencies: true,
  chainWebpack: config => {
    config.plugin('copy').tap(args => {
      const pattern = args[0].patterns && args[0].patterns[0]
      if (pattern) {
        pattern.globOptions = pattern.globOptions || {}
        pattern.globOptions.ignore = [...(pattern.globOptions.ignore || []), '**/favicon.ico']
      }
      return args
    })
  }
})
