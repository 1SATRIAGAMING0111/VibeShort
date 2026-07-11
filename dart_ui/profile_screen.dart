import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_providers/auth_provider.dart';
import '../dart_providers/theme_provider.dart';
import '../dart_providers/video_provider.dart';
import 'login_register_screen.dart';

class ProfileScreen extends ConsumerStatefulWidget {
  const ProfileScreen({super.key});

  @override
  ConsumerState<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends ConsumerState<ProfileScreen> with SingleTickerProviderStateMixin {
  late TabController _tabController;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 3, vsync: this);
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  Future<void> _logout() async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        backgroundColor: AppTheme.darkSurface,
        title: const Text('Keluar Akun', style: TextStyle(color: Colors.white)),
        content: const Text('Apakah Anda yakin ingin keluar dari VibeShort?', style: TextStyle(color: AppTheme.darkTextSecondary)),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Batal', style: TextStyle(color: AppTheme.darkSecondary)),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(context, true),
            style: ElevatedButton.styleFrom(backgroundColor: AppTheme.darkPrimary),
            child: const Text('Keluar'),
          ),
        ],
      ),
    );

    if (confirmed == true && mounted) {
      await ref.read(authProvider.notifier).logout();
      if (mounted) {
        Navigator.pushAndRemoveUntil(
          context,
          MaterialPageRoute(builder: (context) => const LoginRegisterScreen()),
          (route) => false,
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final authState = ref.watch(authProvider);
    final themeMode = ref.watch(themeProvider);
    final videoState = ref.watch(videoProvider);

    return Scaffold(
      backgroundColor: AppTheme.darkBackground,
      appBar: AppBar(
        title: const Text('Profil Saya'),
        actions: [
          // Theme toggler action
          IconButton(
            icon: Icon(
              themeMode == ThemeMode.dark ? Icons.light_mode_rounded : Icons.dark_mode_rounded,
              color: AppTheme.darkSecondary,
            ),
            onPressed: () {
              ref.read(themeProvider.notifier).toggleTheme();
              ScaffoldMessenger.of(context).showSnackBar(
                SnackBar(
                  content: Text(themeMode == ThemeMode.dark ? 'Tema Terang Aktif!' : 'Tema Gelap Sopan Aktif!'),
                  duration: const Duration(seconds: 1),
                ),
              );
            },
          ),
          IconButton(
            icon: const Icon(Icons.logout_rounded, color: AppTheme.darkPrimary),
            onPressed: _logout,
          ),
        ],
      ),
      body: authState.when(
        data: (user) {
          if (user == null) {
            return const Center(child: Text('Profil tidak ditemukan. Silakan masuk akun.'));
          }

          // Filter videos created by current logged-in user
          final myVideos = videoState.videos.where((v) => v.userId == user.id).toList();

          return Column(
            children: [
              const SizedBox(height: 16),
              // User Avatar & Display Details
              Center(
                child: Stack(
                  alignment: Alignment.bottomRight,
                  children: [
                    Container(
                      padding: const EdgeInsets.all(4),
                      decoration: const BoxDecoration(
                        color: AppTheme.darkPrimary,
                        shape: BoxShape.circle,
                      ),
                      child: CircleAvatar(
                        radius: 50,
                        backgroundImage: NetworkImage(user.avatarUrl),
                      ),
                    ),
                    IconButton(
                      icon: const Icon(Icons.add_photo_alternate_rounded, color: Colors.white),
                      style: IconButton.styleFrom(
                        backgroundColor: AppTheme.darkSecondary,
                        shape: const CircleBorder(),
                        padding: const EdgeInsets.all(8),
                      ),
                      onPressed: () {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(content: Text('Fitur ubah foto profil dalam pengembangan...')),
                        );
                      },
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),
              Text(
                user.displayName,
                style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white),
              ),
              Text(
                '@${user.username}',
                style: const TextStyle(color: AppTheme.darkSecondary, fontWeight: FontWeight.w500),
              ),
              const SizedBox(height: 8),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 32),
                child: Text(
                  user.bio,
                  textAlign: TextAlign.center,
                  style: const TextStyle(color: AppTheme.darkTextSecondary),
                ),
              ),
              const SizedBox(height: 16),

              // Wallet Coin Indicator
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                decoration: BoxDecoration(
                  color: Colors.yellow.shade900.withOpacity(0.2),
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(color: Colors.amber),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Icon(Icons.monetization_on_rounded, color: Colors.amber, size: 20),
                    const SizedBox(width: 8),
                    Text(
                      '${user.coins} Koin Vibe',
                      style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 24),

              // Engagement Stats Grid (Followers, Following, Likes)
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                children: [
                  _buildStatItem('Mengikuti', user.followingCount.toString()),
                  _buildStatItem('Pengikut', user.followersCount.toString()),
                  _buildStatItem('Suka', user.totalLikes.toString()),
                ],
              ),
              const SizedBox(height: 24),

              // Tab bars for lists
              TabBar(
                controller: _tabController,
                indicatorColor: AppTheme.darkPrimary,
                labelColor: Colors.white,
                unselectedLabelColor: AppTheme.darkTextSecondary,
                tabs: const [
                  Tab(icon: Icon(Icons.grid_on_rounded), text: 'Karya'),
                  Tab(icon: Icon(Icons.favorite_border_rounded), text: 'Disukai'),
                  Tab(icon: Icon(Icons.bookmark_border_rounded), text: 'Disimpan'),
                ],
              ),

              // Tab views
              Expanded(
                child: TabBarView(
                  controller: _tabController,
                  children: [
                    // WORKS Tab Grid View
                    myVideos.isEmpty
                        ? _buildEmptyState('Anda belum membagikan video apapun.')
                        : GridView.builder(
                            padding: const EdgeInsets.all(8),
                            gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                              crossAxisCount: 3,
                              childAspectRatio: 2 / 3,
                              crossAxisSpacing: 8,
                              mainAxisSpacing: 8,
                            ),
                            itemCount: myVideos.length,
                            itemBuilder: (context, index) {
                              final video = myVideos[index];
                              return ClipRRect(
                                borderRadius: BorderRadius.circular(12),
                                child: Stack(
                                  fit: StackFit.expand,
                                  children: [
                                    Image.network(video.thumbnailUrl, fit: BoxCoverValue.cover),
                                    Container(
                                      decoration: const BoxDecoration(
                                        gradient: LinearGradient(
                                          begin: Alignment.topCenter,
                                          end: Alignment.bottomCenter,
                                          colors: [Colors.transparent, Colors.black54],
                                        ),
                                      ),
                                    ),
                                    Positioned(
                                      left: 8,
                                      bottom: 8,
                                      child: Row(
                                        children: [
                                          const Icon(Icons.play_arrow_rounded, color: Colors.white, size: 16),
                                          const SizedBox(width: 4),
                                          Text(
                                            video.likesCount.toString(),
                                            style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 12),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ],
                                ),
                              );
                            },
                          ),

                    // LIKED Tab Grid
                    _buildEmptyState('Belum ada video yang disukai.'),

                    // SAVED Tab Grid
                    _buildEmptyState('Belum ada video yang Anda simpan.'),
                  ],
                ),
              ),
            ],
          );
        },
        loading: () => const Center(child: CircularProgressIndicator(color: AppTheme.darkPrimary)),
        error: (error, stackTrace) => Center(
          child: Text('Terjadi kesalahan: ${error.toString()}'),
        ),
      ),
    );
  }

  Widget _buildStatItem(String title, String count) {
    return Column(
      children: [
        Text(
          count,
          style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: Colors.white),
        ),
        const SizedBox(height: 4),
        Text(
          title,
          style: const TextStyle(fontSize: 12, color: AppTheme.darkTextSecondary),
        ),
      ],
    );
  }

  Widget _buildEmptyState(String message) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            const Icon(Icons.movie_filter_rounded, size: 48, color: Colors.white24),
            const SizedBox(height: 12),
            Text(
              message,
              style: const TextStyle(color: AppTheme.darkTextSecondary),
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}

class BoxCoverValue {
  static const cover = BoxFit.cover;
}
