import { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.autoservice.app',
  appName: 'AutoService',
  webDir: 'src/main/resources/static',
  server: {
    url: 'https://autoservice-production-2b799055.up.railway.app',
    cleartext: false
  }
};

export default config;
