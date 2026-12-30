import React from 'react';
import { SafeAreaView, StyleSheet } from 'react-native';
import { WebView } from 'react-native-webview';

export default function App() {
  return (
    <SafeAreaView style={styles.box}>
      <WebView
        source={{ uri: 'https://bhhhh.app.n8n.cloud/assistant/2d4d27f5-e584-48d9-8d09-ac12f453864d' }}
        style={styles.web}
        javaScriptEnabled
        domStorageEnabled
        sharedCookiesEnabled
        thirdPartyCookiesEnabled
      />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  box: { flex: 1 },
  web: { flex: 1 },
});
