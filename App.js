import React, { useCallback, useEffect } from 'react';
import { SafeAreaView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import * as WebBrowser from 'expo-web-browser';

const URL = 'https://bhhhh.app.n8n.cloud/assistant/2d4d27f5-e584-48d9-8d09-ac12f453864d';

export default function App() {
  const open = useCallback(async () => {
    await WebBrowser.openBrowserAsync(URL, {
      toolbarColor: '#111111',
      showTitle: false,
    });
  }, []);

  useEffect(() => {
    open();
  }, [open]);

  return (
    <SafeAreaView style={styles.box}>
      <View style={styles.center}>
        <Text style={styles.title}>BhhhhApp</Text>
        <TouchableOpacity style={styles.btn} onPress={open}>
          <Text style={styles.btnText}>فتح الموقع في Chrome</Text>
        </TouchableOpacity>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  box: { flex: 1, backgroundColor: '#111111' },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 24 },
  title: { color: '#ffffff', fontSize: 22, marginBottom: 20 },
  btn: { backgroundColor: '#2f6fed', paddingVertical: 12, paddingHorizontal: 24, borderRadius: 8 },
  btnText: { color: '#ffffff', fontSize: 16 },
});
