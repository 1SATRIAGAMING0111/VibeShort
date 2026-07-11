import 'package:flutter/material.dart';
import '../dart_providers/theme_provider.dart';

class NotificationsScreen extends StatelessWidget {
  const NotificationsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final List<Map<String, String>> mockNotifications = [
      {
        'id': '1',
        'type': 'like',
        'title': 'Rudi menyukai video Anda',
        'body': 'Menyukai "Berbagi vibes positif di akhir pekan! 🎉"',
        'time': '5 menit yang lalu',
        'avatar': 'https://api.dicebear.com/7.x/adventurer/svg?seed=Rudi',
      },
      {
        'id': '2',
        'type': 'comment',
        'title': 'Anissa mengomentari karya Anda',
        'body': '"Wah asyik banget videonya, bikin tenang dengernya! 😍"',
        'time': '30 menit yang lalu',
        'avatar': 'https://api.dicebear.com/7.x/adventurer/svg?seed=Anissa',
      },
      {
        'id': '3',
        'type': 'follow',
        'title': 'KreatorBeken mulai mengikuti Anda',
        'body': 'Kini menjadi pengikut baru Anda di VibeShort.',
        'time': '2 jam yang lalu',
        'avatar': 'https://api.dicebear.com/7.x/adventurer/svg?seed=Beken',
      },
      {
        'id': '4',
        'type': 'like',
        'title': 'Siti menyukai video Anda',
        'body': 'Menyukai video traveling "Pesona Pantai Kuta Tersembunyi 🌴"',
        'time': '1 hari yang lalu',
        'avatar': 'https://api.dicebear.com/7.x/adventurer/svg?seed=Siti',
      },
    ];

    return Scaffold(
      backgroundColor: AppTheme.darkBackground,
      appBar: AppBar(
        title: const Text('Kotak Masuk Notifikasi'),
        centerTitle: true,
      ),
      body: mockNotifications.isEmpty
          ? const Center(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(Icons.notifications_paused_rounded, size: 64, color: Colors.white24),
                  SizedBox(height: 16),
                  Text(
                    'Belum ada aktivitas baru.',
                    style: TextStyle(color: AppTheme.darkTextSecondary),
                  ),
                ],
              ),
            )
          : ListView.builder(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
              itemCount: mockNotifications.length,
              itemBuilder: (context, index) {
                final notif = mockNotifications[index];
                IconData leadingIcon;
                Color leadingColor;

                switch (notif['type']) {
                  case 'like':
                    leadingIcon = Icons.favorite_rounded;
                    leadingColor = AppTheme.darkPrimary;
                    break;
                  case 'comment':
                    leadingIcon = Icons.comment_rounded;
                    leadingColor = AppTheme.darkSecondary;
                    break;
                  case 'follow':
                    leadingIcon = Icons.person_add_rounded;
                    leadingColor = AppTheme.darkAccent;
                    break;
                  default:
                    leadingIcon = Icons.notifications_rounded;
                    leadingColor = Colors.white;
                }

                return Card(
                  margin: const EdgeInsets.symmetric(vertical: 8),
                  color: AppTheme.darkSurface,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                  child: ListTile(
                    contentPadding: const EdgeInsets.all(12),
                    leading: Stack(
                      alignment: Alignment.bottomRight,
                      children: [
                        CircleAvatar(
                          radius: 24,
                          backgroundImage: NetworkImage(notif['avatar']!),
                        ),
                        Container(
                          padding: const EdgeInsets.all(4),
                          decoration: BoxDecoration(
                            color: leadingColor,
                            shape: BoxShape.circle,
                          ),
                          child: Icon(
                            leadingIcon,
                            size: 10,
                            color: Colors.white,
                          ),
                        ),
                      ],
                    ),
                    title: Text(
                      notif['title']!,
                      style: const TextStyle(fontWeight: FontWeight.bold, color: Colors.white, fontSize: 14),
                    ),
                    subtitle: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const SizedBox(height: 4),
                        Text(
                          notif['body']!,
                          style: const TextStyle(color: AppTheme.darkTextSecondary, fontSize: 12),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          notif['time']!,
                          style: const TextStyle(color: Colors.white30, fontSize: 10),
                        ),
                      ],
                    ),
                    trailing: const Icon(Icons.arrow_forward_ios_rounded, size: 14, color: Colors.white24),
                    onTap: () {
                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(content: Text('Membuka notifikasi ${notif['title']}')),
                      );
                    },
                  ),
                );
              },
            ),
    );
  }
}
